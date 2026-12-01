/*
    FOOTBALL IQ
    COMPETITION MIGRATION - REVIEWED VERSION

    Source baseline: ERD & Data Dictionary Revision 4
    MVP provider metadata:
      PitchAPI competition ID: l_4WFCIZ
      Competition name: Premier League
      Provider country code: ENG
      Season: 2026/2027
      Source name: pitchapi

    Country normalization:
      PitchAPI ENG -> ISO 3166-1 alpha-2 GB (United Kingdom)
      Country.code remains CHAR(2). Do not store ENG.

    IMPORTANT:
      - This migration has NOT been executed.
      - Stop the entire application before execution:
        scheduler, manual sync, and any other process writing Match/SyncRun.
      - Take and verify a database backup.
      - Deploy compatible Java code before restarting the application.
      - This script deliberately aborts if the existing data does not match
        the reviewed 2026/2027 Premier League baseline.
      - Run this script only once. It is intentionally not re-runnable.
*/

SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRY
    BEGIN TRANSACTION;

    ------------------------------------------------------------
    -- STEP 1 - PRECONDITIONS
    ------------------------------------------------------------

    IF DB_NAME() <> N'FOOTBALL_IQ'
        THROW 51100, 'Wrong database. Expected FOOTBALL_IQ.', 1;

    IF OBJECT_ID(N'dbo.users', N'U') IS NULL
        OR OBJECT_ID(N'dbo.Team', N'U') IS NULL
        OR OBJECT_ID(N'dbo.Match', N'U') IS NULL
        OR OBJECT_ID(N'dbo.SyncRun', N'U') IS NULL
        THROW 51101, 'Required existing table is missing.', 1;

    IF OBJECT_ID(N'dbo.Country', N'U') IS NOT NULL
        OR OBJECT_ID(N'dbo.Competition', N'U') IS NOT NULL
        OR OBJECT_ID(N'dbo.CompetitionSeason', N'U') IS NOT NULL
        THROW 51102, 'At least one target table already exists. Stop and inspect the schema.', 1;

    IF COL_LENGTH(N'dbo.Match', N'competition_season_id') IS NOT NULL
        OR COL_LENGTH(N'dbo.SyncRun', N'competition_season_id') IS NOT NULL
        OR COL_LENGTH(N'dbo.users', N'preferred_country_id') IS NOT NULL
        THROW 51103, 'At least one target column already exists. Stop and inspect the schema.', 1;

    ------------------------------------------------------------
    -- STEP 2 - MVP SEED DATA AND EXPECTED BASELINE
    ------------------------------------------------------------

    DECLARE @CountryCode CHAR(2) = 'GB';
    DECLARE @CountryName NVARCHAR(100) = N'United Kingdom';
    DECLARE @ProviderCountryCode VARCHAR(10) = 'ENG';

    DECLARE @CompetitionExternalId NVARCHAR(100) = N'l_4WFCIZ';
    DECLARE @CompetitionSourceName NVARCHAR(100) = N'pitchapi';
    DECLARE @CompetitionName NVARCHAR(200) = N'Premier League';
    DECLARE @CompetitionType VARCHAR(30) = 'DOMESTIC_LEAGUE';
    DECLARE @Season NVARCHAR(30) = N'2026/2027';
    DECLARE @ExternalSeasonId NVARCHAR(100) = NULL;

    DECLARE @ExpectedMatchCount BIGINT = 380;
    DECLARE @ExpectedTeamCount BIGINT = 20;
    DECLARE @ExpectedMatchesPerTeamPerVenue BIGINT = 19;
    DECLARE @ExpectedPairCount BIGINT = 190;

    -- Safety switch. Keep enabled only because the baseline checks below
    -- must pass and all existing Match rows have been reviewed as this season.
    DECLARE @AllowBackfillAllMatches BIT = 1;

    IF @ProviderCountryCode <> 'ENG' OR @CountryCode <> 'GB'
        THROW 51104, 'Country code normalization does not match the reviewed PitchAPI mapping.', 1;

    ------------------------------------------------------------
    -- STEP 3 - VERIFY EXISTING SOURCE AND DATA BASELINE
    ------------------------------------------------------------

    IF EXISTS
    (
        SELECT 1
        FROM dbo.[Match]
        WHERE source_name <> @CompetitionSourceName
           OR source_name IS NULL
           OR external_id IS NULL
           OR match_time IS NULL
    )
        THROW 51105, 'Match contains an unexpected source or NULL required values.', 1;

    IF (SELECT COUNT_BIG(*) FROM dbo.[Match]) <> @ExpectedMatchCount
        THROW 51106, 'Match count differs from the reviewed baseline of 380. Migration aborted.', 1;

    IF EXISTS
    (
        SELECT 1
        FROM dbo.Team
        WHERE source_name <> @CompetitionSourceName
           OR source_name IS NULL
           OR external_id IS NULL
    )
        THROW 51107, 'Team contains an unexpected source or NULL required values.', 1;

    IF (SELECT COUNT_BIG(*) FROM dbo.Team) <> @ExpectedTeamCount
        THROW 51108, 'Team count differs from the reviewed baseline of 20. Migration aborted.', 1;

    IF EXISTS
    (
        SELECT 1
        FROM dbo.SyncRun
        WHERE source_name <> @CompetitionSourceName
           OR source_name IS NULL
           OR started_at IS NULL
    )
        THROW 51109, 'SyncRun contains an unexpected source or NULL required values.', 1;

    -- Every Match must reference two existing teams from the same provider.
    IF EXISTS
    (
        SELECT 1
        FROM dbo.[Match] m
        LEFT JOIN dbo.Team ht ON ht.id = m.home_team_id
        LEFT JOIN dbo.Team at ON at.id = m.away_team_id
        WHERE ht.id IS NULL
           OR at.id IS NULL
           OR ht.source_name <> @CompetitionSourceName
           OR at.source_name <> @CompetitionSourceName
           OR m.home_team_id = m.away_team_id
    )
        THROW 51110, 'Match contains an invalid or unexpected team reference.', 1;

    -- In a 20-team double round-robin season, each team has 19 home
    -- matches and 19 away matches.
    IF EXISTS
    (
        SELECT t.id
        FROM dbo.Team t
        LEFT JOIN dbo.[Match] m ON m.home_team_id = t.id
        GROUP BY t.id
        HAVING COUNT_BIG(m.id) <> @ExpectedMatchesPerTeamPerVenue
    )
        THROW 51111, 'At least one team does not have exactly 19 home matches.', 1;

    IF EXISTS
    (
        SELECT t.id
        FROM dbo.Team t
        LEFT JOIN dbo.[Match] m ON m.away_team_id = t.id
        GROUP BY t.id
        HAVING COUNT_BIG(m.id) <> @ExpectedMatchesPerTeamPerVenue
    )
        THROW 51112, 'At least one team does not have exactly 19 away matches.', 1;

    -- There must be 190 unordered team pairs. Each pair must meet twice,
    -- with each team hosting once.
    IF
    (
        SELECT COUNT_BIG(*)
        FROM
        (
            SELECT
                CASE WHEN home_team_id < away_team_id
                     THEN home_team_id ELSE away_team_id END AS team_low,
                CASE WHEN home_team_id < away_team_id
                     THEN away_team_id ELSE home_team_id END AS team_high
            FROM dbo.[Match]
            GROUP BY
                CASE WHEN home_team_id < away_team_id
                     THEN home_team_id ELSE away_team_id END,
                CASE WHEN home_team_id < away_team_id
                     THEN away_team_id ELSE home_team_id END
        ) AS pairs
    ) <> @ExpectedPairCount
        THROW 51113, 'The fixture list does not contain exactly 190 distinct team pairs.', 1;

    IF EXISTS
    (
        SELECT 1
        FROM
        (
            SELECT
                CASE WHEN home_team_id < away_team_id
                     THEN home_team_id ELSE away_team_id END AS team_low,
                CASE WHEN home_team_id < away_team_id
                     THEN away_team_id ELSE home_team_id END AS team_high,
                COUNT_BIG(*) AS meeting_count,
                SUM(CASE WHEN home_team_id < away_team_id
                         THEN 1 ELSE 0 END) AS team_low_home_count
            FROM dbo.[Match]
            GROUP BY
                CASE WHEN home_team_id < away_team_id
                     THEN home_team_id ELSE away_team_id END,
                CASE WHEN home_team_id < away_team_id
                     THEN away_team_id ELSE home_team_id END
        ) AS pairs
        WHERE meeting_count <> 2
           OR team_low_home_count <> 1
    )
        THROW 51114, 'At least one team pair does not meet exactly twice with one home match each.', 1;

    IF @AllowBackfillAllMatches <> 1
        THROW 51115, 'Backfill safety switch is disabled. Migration aborted.', 1;

    ------------------------------------------------------------
    -- STEP 4 - CREATE COUNTRY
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
    -- STEP 5 - CREATE COMPETITION
    ------------------------------------------------------------

    CREATE TABLE dbo.Competition
    (
        id          BIGINT IDENTITY(1,1) NOT NULL,
        country_id  BIGINT NULL,
        external_id NVARCHAR(100) NOT NULL,
        source_name NVARCHAR(100) NOT NULL,
        name        NVARCHAR(200) NOT NULL,
        type        VARCHAR(30) NOT NULL,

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
                'INTERNATIONAL'
            )
        )
    );

    CREATE UNIQUE INDEX UX_Competition_Source_External
        ON dbo.Competition(source_name, external_id);

    ------------------------------------------------------------
    -- STEP 6 - CREATE COMPETITION SEASON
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
    -- STEP 7 - SEED COUNTRY, COMPETITION AND SEASON
    ------------------------------------------------------------

    INSERT INTO dbo.Country(code, name)
    VALUES (@CountryCode, @CountryName);

    DECLARE @CountryId BIGINT =
        CONVERT(BIGINT, SCOPE_IDENTITY());

    INSERT INTO dbo.Competition
    (
        country_id,
        external_id,
        source_name,
        name,
        type
    )
    VALUES
    (
        @CountryId,
        @CompetitionExternalId,
        @CompetitionSourceName,
        @CompetitionName,
        @CompetitionType
    );

    DECLARE @CompetitionId BIGINT =
        CONVERT(BIGINT, SCOPE_IDENTITY());

    INSERT INTO dbo.CompetitionSeason
    (
        competition_id,
        season,
        external_season_id,
        is_active
    )
    VALUES
    (
        @CompetitionId,
        @Season,
        @ExternalSeasonId,
        1
    );

    DECLARE @CompetitionSeasonId BIGINT =
        CONVERT(BIGINT, SCOPE_IDENTITY());

    ------------------------------------------------------------
    -- STEP 8 - ADD MATCH SEASON FK AND BACKFILL
    ------------------------------------------------------------

    ALTER TABLE dbo.[Match]
        ADD competition_season_id BIGINT NULL;

    -- Execute separately because the new column must exist before
    -- SQL Server compiles statements that reference it.
    EXEC sys.sp_executesql
        N'
        UPDATE dbo.[Match]
        SET competition_season_id = @SeasonId
        WHERE source_name = @SourceName;
        ',
        N'@SeasonId BIGINT, @SourceName NVARCHAR(100)',
        @SeasonId = @CompetitionSeasonId,
        @SourceName = @CompetitionSourceName;

    DECLARE @MatchBackfillIncomplete BIT = 0;

    EXEC sys.sp_executesql
        N'
        SELECT @HasNull =
            CASE WHEN EXISTS
            (
                SELECT 1
                FROM dbo.[Match]
                WHERE competition_season_id IS NULL
            )
            THEN 1 ELSE 0 END;
        ',
        N'@HasNull BIT OUTPUT',
        @HasNull = @MatchBackfillIncomplete OUTPUT;

    IF @MatchBackfillIncomplete = 1
        THROW 51116, 'Match backfill is incomplete. Migration aborted.', 1;

    EXEC sys.sp_executesql
        N'
        ALTER TABLE dbo.[Match]
            ALTER COLUMN competition_season_id BIGINT NOT NULL;

        ALTER TABLE dbo.[Match]
            ADD CONSTRAINT FK_Match_CompetitionSeason
            FOREIGN KEY (competition_season_id)
            REFERENCES dbo.CompetitionSeason(id);
        ';

    ------------------------------------------------------------
    -- STEP 9 - ADD SYNCRUN SEASON FK
    -- Existing historical SyncRun rows intentionally remain NULL.
    ------------------------------------------------------------

    ALTER TABLE dbo.SyncRun
        ADD competition_season_id BIGINT NULL;

    EXEC sys.sp_executesql
        N'
        ALTER TABLE dbo.SyncRun
            ADD CONSTRAINT FK_SyncRun_CompetitionSeason
            FOREIGN KEY (competition_season_id)
            REFERENCES dbo.CompetitionSeason(id);
        ';

    ------------------------------------------------------------
    -- STEP 10 - ADD USER PREFERRED COUNTRY FK
    ------------------------------------------------------------

    ALTER TABLE dbo.users
        ADD preferred_country_id BIGINT NULL;

    ALTER TABLE dbo.users
        ADD CONSTRAINT FK_users_Country
            FOREIGN KEY (preferred_country_id)
            REFERENCES dbo.Country(id);

    ------------------------------------------------------------
    -- STEP 11 - CREATE INDEXES REQUIRED BY ERD QUERY PATTERNS
    ------------------------------------------------------------

    EXEC sys.sp_executesql
        N'
        CREATE INDEX IX_Match_CompetitionSeason_MatchTime
            ON dbo.[Match](competition_season_id, match_time);
        ';

    CREATE INDEX IX_Match_HomeTeam_MatchTime
        ON dbo.[Match](home_team_id, match_time);

    CREATE INDEX IX_Match_AwayTeam_MatchTime
        ON dbo.[Match](away_team_id, match_time);

    EXEC sys.sp_executesql
        N'
        CREATE INDEX IX_SyncRun_CompetitionSeason_StartedAt
            ON dbo.SyncRun(competition_season_id, started_at DESC);
        ';

    -- Existing IX_SyncRun_Status_EndedAt is retained.

    ------------------------------------------------------------
    -- STEP 12 - POST-MIGRATION VALIDATION
    ------------------------------------------------------------

    -- 12.1 All 380 existing matches must reference this season.
    DECLARE @AssignedMatchCount BIGINT = 0;

    EXEC sys.sp_executesql
        N'
        SELECT @MatchCount = COUNT_BIG(*)
        FROM dbo.[Match]
        WHERE competition_season_id = @SeasonId;
        ',
        N'@SeasonId BIGINT, @MatchCount BIGINT OUTPUT',
        @SeasonId = @CompetitionSeasonId,
        @MatchCount = @AssignedMatchCount OUTPUT;

    IF @AssignedMatchCount <> @ExpectedMatchCount
        THROW 51117, 'Post-check failed: not all 380 matches are assigned to the new season.', 1;

    -- 12.2 Competition seed must match all reviewed values.
    IF NOT EXISTS
    (
        SELECT 1
        FROM dbo.Competition
        WHERE id = @CompetitionId
          AND source_name = @CompetitionSourceName
          AND external_id = @CompetitionExternalId
          AND name = @CompetitionName
          AND type = @CompetitionType
          AND country_id = @CountryId
    )
        THROW 51118, 'Post-check failed: Competition seed is incorrect.', 1;

    -- 12.3 CompetitionSeason seed must match the reviewed season.
    IF NOT EXISTS
    (
        SELECT 1
        FROM dbo.CompetitionSeason
        WHERE id = @CompetitionSeasonId
          AND competition_id = @CompetitionId
          AND season = @Season
          AND external_season_id IS NULL
          AND is_active = 1
    )
        THROW 51119, 'Post-check failed: CompetitionSeason seed is incorrect.', 1;

    -- 12.4 Historical SyncRun rows must all remain NULL.
    DECLARE @HistoricalSyncRunSeasonCount BIGINT = 0;

    EXEC sys.sp_executesql
        N'
        SELECT @NonNullCount = COUNT_BIG(*)
        FROM dbo.SyncRun
        WHERE competition_season_id IS NOT NULL;
        ',
        N'@NonNullCount BIGINT OUTPUT',
        @NonNullCount = @HistoricalSyncRunSeasonCount OUTPUT;

    IF @HistoricalSyncRunSeasonCount <> 0
        THROW 51120, 'Post-check failed: historical SyncRun rows were unexpectedly assigned a season.', 1;

    -- 12.5 All 20 original teams must remain present.
    IF (SELECT COUNT_BIG(*) FROM dbo.Team) <> @ExpectedTeamCount
        THROW 51121, 'Post-check failed: Team count differs from the baseline of 20.', 1;

    -- 12.6 Country seed must be correct.
    IF NOT EXISTS
    (
        SELECT 1
        FROM dbo.Country
        WHERE id = @CountryId
          AND code = @CountryCode
          AND name = @CountryName
    )
        THROW 51122, 'Post-check failed: Country seed is incorrect.', 1;

    -- 12.7 Every Match must reference an existing CompetitionSeason.
    DECLARE @InvalidMatchSeasonReference BIT = 0;

    EXEC sys.sp_executesql
        N'
        SELECT @HasInvalidReference =
            CASE WHEN EXISTS
            (
                SELECT 1
                FROM dbo.[Match] m
                LEFT JOIN dbo.CompetitionSeason cs
                    ON cs.id = m.competition_season_id
                WHERE cs.id IS NULL
            )
            THEN 1 ELSE 0 END;
        ',
        N'@HasInvalidReference BIT OUTPUT',
        @HasInvalidReference = @InvalidMatchSeasonReference OUTPUT;

    IF @InvalidMatchSeasonReference = 1
        THROW 51123, 'Post-check failed: Match contains an invalid CompetitionSeason reference.', 1;

    -- 12.8 Verify the expected season is the only active season
    -- for this Competition.
    IF
    (
        SELECT COUNT_BIG(*)
        FROM dbo.CompetitionSeason
        WHERE competition_id = @CompetitionId
          AND is_active = 1
    ) <> 1
        THROW 51124, 'Post-check failed: Competition must have exactly one active season.', 1;

    PRINT 'All pre-migration and post-migration validation checks passed.';

    COMMIT TRANSACTION;

    PRINT 'Competition migration completed successfully.';
    PRINT 'Deploy/verify compatible Java code before restarting the application and sync scheduler.';

END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0
        ROLLBACK TRANSACTION;

    PRINT 'Competition migration failed. Transaction rolled back.';
    PRINT ERROR_MESSAGE();

    THROW;
END CATCH;


USE FOOTBALL_IQ;
GO

SET NOCOUNT ON;

-- 1. Kiểm tra ba bảng migration
SELECT
    name AS table_name,
    CASE
        WHEN OBJECT_ID(N'dbo.' + name, N'U') IS NOT NULL
            THEN N'EXISTS'
        ELSE N'MISSING'
        END AS table_status
FROM (VALUES
          (N'Country'),
          (N'Competition'),
          (N'CompetitionSeason')
     ) AS expected(name);

-- 2. Kiểm tra các cột được bổ sung
SELECT
    OBJECT_SCHEMA_NAME(c.object_id) AS schema_name,
    OBJECT_NAME(c.object_id) AS table_name,
    c.name AS column_name
FROM sys.columns c
WHERE
    (c.object_id = OBJECT_ID(N'dbo.Match')
        AND c.name = N'competition_season_id')
   OR
    (c.object_id = OBJECT_ID(N'dbo.SyncRun')
        AND c.name = N'competition_season_id')
   OR
    (c.object_id = OBJECT_ID(N'dbo.users')
        AND c.name = N'preferred_country_id')
ORDER BY table_name, column_name;