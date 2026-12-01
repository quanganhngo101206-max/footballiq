/*
    FOOTBALL IQ - FRESH DATABASE INSTALL
    Source:
      - ERD_Data_Direction_Revision4_reviewed.md
      - 01_create_schema.sql
      - 04_competition_migration_reviewed.sql
      - Java entity mappings in footballiq(20261119-063307).zip

    WARNING:
      This script DROPS the existing FOOTBALL_IQ database permanently.
      Stop the Spring Boot application and every process using this database.
      Run this script against SQL Server with permission to DROP/CREATE DATABASE.

    Notes:
      - Creates the 9 ERD entities and the match lineup cache from an empty database.
      - Seeds Country + Premier League + season 2026/2027 using the
        reviewed competition migration values.
      - Does NOT fabricate teams or fixtures. Team and Match remain empty
        until the application syncs real provider data.
      - Match.status has no CHECK constraint because UC07 status mapping
        is explicitly not finalized in ERD Revision 4.
      - FollowedTeam uses created_at as defined by ERD and 01_create_schema.sql.
*/

USE master;
GO

IF DB_ID(N'FOOTBALL_IQ') IS NOT NULL
BEGIN
    ALTER DATABASE FOOTBALL_IQ SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE FOOTBALL_IQ;
END;
GO

CREATE DATABASE FOOTBALL_IQ;
GO

USE FOOTBALL_IQ;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRY
    BEGIN TRANSACTION;

    ------------------------------------------------------------
    -- 1. COUNTRY
    ------------------------------------------------------------
    CREATE TABLE dbo.Country
    (
        id   BIGINT IDENTITY(1,1) NOT NULL,
        code CHAR(2) NOT NULL,
        name NVARCHAR(100) NOT NULL,

        CONSTRAINT PK_Country PRIMARY KEY (id),
        CONSTRAINT UQ_Country_code UNIQUE (code)
    );

    ------------------------------------------------------------
    -- 2. COMPETITION
    ------------------------------------------------------------
    CREATE TABLE dbo.Competition
    (
        id          BIGINT IDENTITY(1,1) NOT NULL,
        country_id  BIGINT NULL,
        external_id NVARCHAR(100) NOT NULL,
        source_name NVARCHAR(100) NOT NULL,
        name        NVARCHAR(200) NOT NULL,
        type        VARCHAR(30) NOT NULL,
        country_code NVARCHAR(3) NULL,
        free_tier_available BIT NULL,

        CONSTRAINT PK_Competition PRIMARY KEY (id),
        CONSTRAINT FK_Competition_Country
            FOREIGN KEY (country_id) REFERENCES dbo.Country(id),
        CONSTRAINT CK_Competition_type CHECK
        (
            type IN
            (
                'DOMESTIC_LEAGUE',
                'DOMESTIC_CUP',
                'CONTINENTAL',
                'INTERNATIONAL',
                'UNKNOWN'
            )
        )
    );

    CREATE UNIQUE INDEX UX_Competition_Source_External
        ON dbo.Competition(source_name, external_id);

    ------------------------------------------------------------
    -- 3. COMPETITION SEASON
    ------------------------------------------------------------
    CREATE TABLE dbo.CompetitionSeason
    (
        id                 BIGINT IDENTITY(1,1) NOT NULL,
        competition_id     BIGINT NOT NULL,
        season             NVARCHAR(30) NOT NULL,
        external_season_id NVARCHAR(100) NULL,
        start_date         DATE NULL,
        end_date           DATE NULL,
        is_active          BIT NOT NULL
            CONSTRAINT DF_CompetitionSeason_is_active DEFAULT 0,

        CONSTRAINT PK_CompetitionSeason PRIMARY KEY (id),
        CONSTRAINT FK_CompetitionSeason_Competition
            FOREIGN KEY (competition_id) REFERENCES dbo.Competition(id),
        CONSTRAINT UQ_CompetitionSeason_Competition_Season
            UNIQUE (competition_id, season)
    );

    CREATE UNIQUE INDEX UX_CompetitionSeason_Active
        ON dbo.CompetitionSeason(competition_id)
        WHERE is_active = 1;

    ------------------------------------------------------------
    -- 4. USERS
    ------------------------------------------------------------
    CREATE TABLE dbo.users
    (
        id BIGINT IDENTITY(1,1) NOT NULL,
        email NVARCHAR(254) NOT NULL,
        password_hash NVARCHAR(255) NOT NULL,
        role VARCHAR(10) NOT NULL
            CONSTRAINT DF_users_role DEFAULT 'USER',
        enabled BIT NOT NULL
            CONSTRAINT DF_users_enabled DEFAULT 1,
        preferred_country_id BIGINT NULL,

        CONSTRAINT PK_users PRIMARY KEY (id),
        CONSTRAINT UQ_users_email UNIQUE (email),
        CONSTRAINT CK_users_role CHECK (role IN ('USER', 'ADMIN')),
        CONSTRAINT FK_users_Country
            FOREIGN KEY (preferred_country_id) REFERENCES dbo.Country(id)
    );

    ------------------------------------------------------------
    -- 5. TEAM
    ------------------------------------------------------------
    CREATE TABLE dbo.Team
    (
        id BIGINT IDENTITY(1,1) NOT NULL,
        external_id NVARCHAR(100) NOT NULL,
        source_name NVARCHAR(100) NOT NULL,
        name NVARCHAR(200) NOT NULL,
        last_synced_at DATETIME2 NOT NULL,
        content_changed_at DATETIME2 NOT NULL,

        CONSTRAINT PK_Team PRIMARY KEY (id),
        CONSTRAINT UQ_Team_Source_External
            UNIQUE (source_name, external_id)
    );

    ------------------------------------------------------------
    -- 6. MATCH
    ------------------------------------------------------------
    CREATE TABLE dbo.[Match]
    (
        id BIGINT IDENTITY(1,1) NOT NULL,
        external_id NVARCHAR(100) NOT NULL,
        source_name NVARCHAR(100) NOT NULL,
        competition_season_id BIGINT NOT NULL,
        home_team_id BIGINT NOT NULL,
        away_team_id BIGINT NOT NULL,
        match_time DATETIME2 NOT NULL,
        match_time_known BIT NOT NULL
            CONSTRAINT DF_Match_MatchTimeKnown DEFAULT (1),
        status VARCHAR(30) NOT NULL,
        home_score INT NULL,
        away_score INT NULL,
        duration_minutes INT NULL,
        last_synced_at DATETIME2 NOT NULL,
        content_changed_at DATETIME2 NOT NULL,

        CONSTRAINT PK_Match PRIMARY KEY (id),
        CONSTRAINT UQ_Match_Source_External
            UNIQUE (source_name, external_id),
        CONSTRAINT FK_Match_CompetitionSeason
            FOREIGN KEY (competition_season_id)
            REFERENCES dbo.CompetitionSeason(id),
        CONSTRAINT FK_Match_HomeTeam
            FOREIGN KEY (home_team_id) REFERENCES dbo.Team(id),
        CONSTRAINT FK_Match_AwayTeam
            FOREIGN KEY (away_team_id) REFERENCES dbo.Team(id),
        CONSTRAINT CK_Match_DifferentTeams
            CHECK (home_team_id <> away_team_id),
        CONSTRAINT CK_Match_Scores CHECK
        (
            (home_score IS NULL AND away_score IS NULL)
            OR
            (
                home_score IS NOT NULL
                AND away_score IS NOT NULL
                AND home_score >= 0
                AND away_score >= 0
            )
        ),
        CONSTRAINT CK_Match_Duration
            CHECK (duration_minutes IS NULL OR duration_minutes > 0)
    );

    ------------------------------------------------------------
    -- 7. MATCH LINEUP CACHE
    ------------------------------------------------------------
    CREATE TABLE dbo.MatchLineupCache
    (
        id BIGINT IDENTITY(1,1) NOT NULL,
        match_id BIGINT NOT NULL,
        payload NVARCHAR(MAX) NOT NULL,
        fetched_at DATETIME2 NOT NULL,

        CONSTRAINT PK_MatchLineupCache PRIMARY KEY (id),
        CONSTRAINT UQ_MatchLineupCache_Match UNIQUE (match_id),
        CONSTRAINT FK_MatchLineupCache_Match
            FOREIGN KEY (match_id) REFERENCES dbo.[Match](id),
        CONSTRAINT CK_MatchLineupCache_Payload_JSON
            CHECK (ISJSON(payload) = 1)
    );

    ------------------------------------------------------------
    -- 8. FOLLOWED TEAM
    ------------------------------------------------------------
    CREATE TABLE dbo.FollowedTeam
    (
        id BIGINT IDENTITY(1,1) NOT NULL,
        user_id BIGINT NOT NULL,
        team_id BIGINT NOT NULL,
        created_at DATETIME2 NOT NULL
            CONSTRAINT DF_FollowedTeam_created_at DEFAULT SYSUTCDATETIME(),

        CONSTRAINT PK_FollowedTeam PRIMARY KEY (id),
        CONSTRAINT FK_FollowedTeam_User
            FOREIGN KEY (user_id) REFERENCES dbo.users(id),
        CONSTRAINT FK_FollowedTeam_Team
            FOREIGN KEY (team_id) REFERENCES dbo.Team(id),
        CONSTRAINT UQ_FollowedTeam_User_Team
            UNIQUE (user_id, team_id)
    );

    ------------------------------------------------------------
    -- 9. AI ANALYSIS VERSION
    ------------------------------------------------------------
    CREATE TABLE dbo.AIAnalysisVersion
    (
        id BIGINT IDENTITY(1,1) NOT NULL,
        match_id BIGINT NOT NULL,
        content NVARCHAR(MAX) NOT NULL,
        input_snapshot NVARCHAR(MAX) NOT NULL,
        ai_provider NVARCHAR(100) NOT NULL,
        is_current BIT NOT NULL
            CONSTRAINT DF_AIAnalysisVersion_is_current DEFAULT 0,
        created_at DATETIME2 NOT NULL,

        CONSTRAINT PK_AIAnalysisVersion PRIMARY KEY (id),
        CONSTRAINT FK_AIAnalysisVersion_Match
            FOREIGN KEY (match_id) REFERENCES dbo.[Match](id),
        CONSTRAINT CK_AIAnalysisVersion_Content_JSON
            CHECK (ISJSON(content) = 1),
        CONSTRAINT CK_AIAnalysisVersion_Snapshot_JSON
            CHECK (ISJSON(input_snapshot) = 1)
    );

    CREATE UNIQUE INDEX UX_AIAnalysisVersion_Current
        ON dbo.AIAnalysisVersion(match_id)
        WHERE is_current = 1;

    ------------------------------------------------------------
    -- 10. SYNC RUN
    ------------------------------------------------------------
    CREATE TABLE dbo.SyncRun
    (
        id BIGINT IDENTITY(1,1) NOT NULL,
        competition_season_id BIGINT NULL,
        source_name NVARCHAR(100) NOT NULL,
        status VARCHAR(30) NOT NULL,
        started_at DATETIME2 NOT NULL,
        ended_at DATETIME2 NULL,
        total_records INT NULL,
        processed_records INT NOT NULL
            CONSTRAINT DF_SyncRun_processed_records DEFAULT 0,
        failed_records INT NOT NULL
            CONSTRAINT DF_SyncRun_failed_records DEFAULT 0,
        error_summary NVARCHAR(MAX) NULL,

        CONSTRAINT PK_SyncRun PRIMARY KEY (id),
        CONSTRAINT FK_SyncRun_CompetitionSeason
            FOREIGN KEY (competition_season_id)
            REFERENCES dbo.CompetitionSeason(id),
        CONSTRAINT CK_SyncRun_Status
            CHECK (status IN ('RUNNING', 'SUCCESS', 'PARTIAL_SUCCESS', 'FAILED')),
        CONSTRAINT CK_SyncRun_EndedAt CHECK
        (
            (status = 'RUNNING' AND ended_at IS NULL)
            OR
            (
                status IN ('SUCCESS', 'PARTIAL_SUCCESS', 'FAILED')
                AND ended_at IS NOT NULL
            )
        ),
        CONSTRAINT CK_SyncRun_TotalRecords
            CHECK (total_records IS NULL OR total_records >= 0),
        CONSTRAINT CK_SyncRun_ProcessedRecords
            CHECK (processed_records >= 0),
        CONSTRAINT CK_SyncRun_FailedRecords
            CHECK (failed_records >= 0)
    );

    ------------------------------------------------------------
    -- QUERY INDEXES
    ------------------------------------------------------------
    CREATE INDEX IX_Match_CompetitionSeason_MatchTime
        ON dbo.[Match](competition_season_id, match_time);

    CREATE INDEX IX_Match_HomeTeam_MatchTime
        ON dbo.[Match](home_team_id, match_time);

    CREATE INDEX IX_Match_AwayTeam_MatchTime
        ON dbo.[Match](away_team_id, match_time);

    CREATE INDEX IX_MatchLineupCache_FetchedAt
        ON dbo.MatchLineupCache(fetched_at);

    CREATE INDEX IX_FollowedTeam_User
        ON dbo.FollowedTeam(user_id);

    CREATE INDEX IX_AIAnalysisVersion_Match_CreatedAt
        ON dbo.AIAnalysisVersion(match_id, created_at DESC);

    CREATE INDEX IX_SyncRun_CompetitionSeason_StartedAt
        ON dbo.SyncRun(competition_season_id, started_at DESC);

    CREATE INDEX IX_SyncRun_Status_EndedAt
        ON dbo.SyncRun(status, ended_at DESC);

    ------------------------------------------------------------
    -- MVP REFERENCE DATA FROM REVIEWED COMPETITION MIGRATION
    ------------------------------------------------------------
    INSERT INTO dbo.Country(code, name)
    VALUES ('GB', N'United Kingdom');

    DECLARE @CountryId BIGINT = CONVERT(BIGINT, SCOPE_IDENTITY());

    INSERT INTO dbo.Competition
    (
        country_id, external_id, source_name, name, type,
        country_code, free_tier_available
    )
    VALUES
    (
        @CountryId,
        N'l_4WFCIZ',
        N'pitchapi',
        N'Premier League',
        'DOMESTIC_LEAGUE',
        N'GB',
        1
    );

    DECLARE @CompetitionId BIGINT = CONVERT(BIGINT, SCOPE_IDENTITY());

    INSERT INTO dbo.CompetitionSeason
    (
        competition_id, season, external_season_id,
        start_date, end_date, is_active
    )
    VALUES
    (
        @CompetitionId,
        N'2026/2027',
        NULL,
        NULL,
        NULL,
        1
    );

    COMMIT TRANSACTION;

    PRINT 'FOOTBALL_IQ schema installation completed successfully.';
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0
        ROLLBACK TRANSACTION;

    PRINT 'FOOTBALL_IQ schema installation failed.';
    PRINT ERROR_MESSAGE();
    THROW;
END CATCH;
GO

------------------------------------------------------------
-- POST-INSTALLATION VALIDATION
------------------------------------------------------------
USE FOOTBALL_IQ;
GO

-- Expected: exactly 10 application tables.
SELECT
    COUNT(*) AS actual_table_count,
    CASE WHEN COUNT(*) = 10 THEN 'OK' ELSE 'CHECK' END AS verification
FROM sys.tables
WHERE schema_id = SCHEMA_ID(N'dbo')
  AND name IN
  (
      N'users', N'Team', N'Match', N'FollowedTeam',
      N'AIAnalysisVersion', N'SyncRun', N'Country', N'MatchLineupCache',
      N'Competition', N'CompetitionSeason'
  );

-- Expected seed data: one Country, one Competition, one active Season.
SELECT
    (SELECT COUNT(*) FROM dbo.Country) AS country_count,
    (SELECT COUNT(*) FROM dbo.Competition) AS competition_count,
    (SELECT COUNT(*) FROM dbo.CompetitionSeason) AS season_count,
    (SELECT COUNT(*) FROM dbo.Team) AS team_count,
    (SELECT COUNT(*) FROM dbo.[Match]) AS match_count,
    (SELECT COUNT(*) FROM dbo.users) AS user_count;

-- Expected: no missing foreign keys or disabled/untrusted foreign keys.
SELECT
    OBJECT_NAME(parent_object_id) AS table_name,
    name AS foreign_key_name,
    is_disabled,
    is_not_trusted
FROM sys.foreign_keys
ORDER BY table_name, name;

-- Expected: all 10 tables and their columns.
SELECT
    TABLE_NAME,
    COLUMN_NAME,
    DATA_TYPE,
    CHARACTER_MAXIMUM_LENGTH,
    IS_NULLABLE
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = N'dbo'
ORDER BY TABLE_NAME, ORDINAL_POSITION;

-- Expected: indexes created by this installation.
SELECT
    OBJECT_NAME(i.object_id) AS table_name,
    i.name AS index_name,
    i.is_unique,
    i.has_filter,
    i.filter_definition
FROM sys.indexes i
WHERE i.object_id IN
(
    OBJECT_ID(N'dbo.users'),
    OBJECT_ID(N'dbo.Team'),
    OBJECT_ID(N'dbo.Match'),
    OBJECT_ID(N'dbo.FollowedTeam'),
    OBJECT_ID(N'dbo.AIAnalysisVersion'),
    OBJECT_ID(N'dbo.SyncRun'),
    OBJECT_ID(N'dbo.MatchLineupCache'),
    OBJECT_ID(N'dbo.Country'),
    OBJECT_ID(N'dbo.Competition'),
    OBJECT_ID(N'dbo.CompetitionSeason')
)
  AND i.name IS NOT NULL
ORDER BY table_name, index_name;

-- Expected: Premier League 2026/2027 is the single active season.
SELECT
    c.code AS country_code,
    c.name AS country_name,
    cp.name AS competition_name,
    cp.source_name,
    cp.external_id,
    cs.season,
    cs.is_active
FROM dbo.CompetitionSeason cs
JOIN dbo.Competition cp ON cp.id = cs.competition_id
LEFT JOIN dbo.Country c ON c.id = cp.country_id;
GO
