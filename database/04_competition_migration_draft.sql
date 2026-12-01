/*
    FOOTBALL IQ
    COMPETITION MIGRATION - REVIEW DRAFT

    Source baseline: ERD & Data Dictionary Revision 4
    Current MVP provider metadata supplied by user:
      PitchAPI competition ID: l_4WFCIZ
      Competition name: Premier League
      Provider country code: ENG
      Season: 2026/2027
      Source name: pitchapi

    Country normalization:
      PitchAPI ENG -> ISO 3166-1 alpha-2 GB (United Kingdom)
      Do NOT store ENG in Country.code. Country.code remains CHAR(2).

    SAFETY:
      - This script has NOT been executed.
      - Stop the whole application before execution (scheduler + manual sync).
      - Take a database backup.
      - Verify that all 380 existing Match rows belong to this exact
        competition/season before changing @AllowBackfillAllMatches to 1.
      - Java SyncService must be deployed compatibly with this migration.
*/
USE FOOTBALL_IQ;
GO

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
        THROW 51102, 'At least one target table already exists. Stop and inspect schema.', 1;

    IF COL_LENGTH(N'dbo.Match', N'competition_season_id') IS NOT NULL
        OR COL_LENGTH(N'dbo.SyncRun', N'competition_season_id') IS NOT NULL
        OR COL_LENGTH(N'dbo.users', N'preferred_country_id') IS NOT NULL
        THROW 51103, 'At least one target column already exists. Stop and inspect schema.', 1;

    ------------------------------------------------------------
    -- STEP 2 - CONFIRMED MVP SEED DATA
    ------------------------------------------------------------
    DECLARE @CountryCode CHAR(2) = 'GB';
    DECLARE @CountryName NVARCHAR(100) = N'United Kingdom';
    DECLARE @ProviderCountryCode VARCHAR(10) = 'ENG'; -- mapping evidence only

    DECLARE @CompetitionExternalId NVARCHAR(100) = N'l_4WFCIZ';
    DECLARE @CompetitionSourceName NVARCHAR(100) = N'pitchapi';
    DECLARE @CompetitionName NVARCHAR(200) = N'Premier League';
    DECLARE @CompetitionType VARCHAR(30) = 'DOMESTIC_LEAGUE';
    DECLARE @Season NVARCHAR(30) = N'2026/2027';
    DECLARE @ExternalSeasonId NVARCHAR(100) = NULL;

    -- Backfill approved after verifying all 380 fixtures belong to
    -- Premier League 2026/2027.
    DECLARE @AllowBackfillAllMatches BIT = 1;
    DECLARE @ExpectedMatchCount BIGINT = 380;

    IF @ProviderCountryCode <> 'ENG' OR @CountryCode <> 'GB'
        THROW 51104, 'Country code normalization does not match the reviewed PitchAPI mapping.', 1;

    ------------------------------------------------------------
    -- STEP 3 - VERIFY SOURCE DISTRIBUTION AND MATCH COUNT
    ------------------------------------------------------------
    IF EXISTS (SELECT 1
               FROM dbo.[Match]
               WHERE source_name <> @CompetitionSourceName
                  OR source_name IS NULL
                  OR external_id IS NULL
                  OR match_time IS NULL)
        THROW 51105, 'Match contains unexpected source or NULL required values.', 1;

    IF (SELECT COUNT_BIG(*) FROM dbo.[Match]) <> @ExpectedMatchCount
        THROW 51106, 'Match count differs from verified STEP 0 baseline (380). Re-run verification.', 1;

    IF EXISTS (SELECT 1
               FROM dbo.Team
               WHERE source_name <> @CompetitionSourceName
                  OR source_name IS NULL
                  OR external_id IS NULL)
        THROW 51107, 'Team contains unexpected source or NULL required values.', 1;

    IF EXISTS (SELECT 1
               FROM dbo.SyncRun
               WHERE source_name <> @CompetitionSourceName
                  OR source_name IS NULL
                  OR started_at IS NULL)
        THROW 51108, 'SyncRun contains unexpected source or NULL required values.', 1;

    IF (SELECT COUNT_BIG(*) FROM dbo.Team) <> 20
        THROW 51115, 'Team count differs from verified baseline (20). Re-run verification.', 1;

    IF @AllowBackfillAllMatches <> 1
        THROW 51109, 'Backfill is deliberately disabled. Confirm historical competition/season ownership before setting the safety switch to 1.', 1;

    ------------------------------------------------------------
    -- STEP 4 - CREATE COUNTRY
    ------------------------------------------------------------
    CREATE TABLE dbo.Country
    (
        id   BIGINT IDENTITY (1,1) NOT NULL,
        code CHAR(2)               NOT NULL,
        name NVARCHAR(100)         NOT NULL,
        CONSTRAINT PK_Country PRIMARY KEY (id),
        CONSTRAINT UQ_Country_code UNIQUE (code)
    );

    ------------------------------------------------------------
    -- STEP 5 - CREATE COMPETITION
    ------------------------------------------------------------
    CREATE TABLE dbo.Competition
    (
        id          BIGINT IDENTITY (1,1) NOT NULL,
        country_id  BIGINT                NULL,
        external_id NVARCHAR(100)         NOT NULL,
        source_name NVARCHAR(100)         NOT NULL,
        name        NVARCHAR(200)         NOT NULL,
        type        VARCHAR(30)           NOT NULL,
        CONSTRAINT PK_Competition PRIMARY KEY (id),
        CONSTRAINT FK_Competition_Country
            FOREIGN KEY (country_id) REFERENCES dbo.Country (id),
        CONSTRAINT CK_Competition_type CHECK (
            type IN ('DOMESTIC_LEAGUE', 'DOMESTIC_CUP', 'CONTINENTAL', 'INTERNATIONAL')
            )
    );

    CREATE UNIQUE INDEX UX_Competition_Source_External
        ON dbo.Competition (source_name, external_id);

    ------------------------------------------------------------
    -- STEP 6 - CREATE COMPETITION SEASON
    ------------------------------------------------------------
    CREATE TABLE dbo.CompetitionSeason
    (
        id                 BIGINT IDENTITY (1,1) NOT NULL,
        competition_id     BIGINT                NOT NULL,
        season             NVARCHAR(30)          NOT NULL,
        external_season_id NVARCHAR(100)         NULL,
        start_date         DATE                  NULL,
        end_date           DATE                  NULL,
        is_active          BIT                   NOT NULL
            CONSTRAINT DF_CompetitionSeason_is_active DEFAULT 0,
        CONSTRAINT PK_CompetitionSeason PRIMARY KEY (id),
        CONSTRAINT FK_CompetitionSeason_Competition
            FOREIGN KEY (competition_id) REFERENCES dbo.Competition (id),
        CONSTRAINT UQ_CompetitionSeason_Competition_Season
            UNIQUE (competition_id, season)
    );

    CREATE UNIQUE INDEX UX_CompetitionSeason_Active
        ON dbo.CompetitionSeason (competition_id)
        WHERE is_active = 1;

    ------------------------------------------------------------
    -- STEP 7 - SEED COUNTRY, COMPETITION AND SEASON
    ------------------------------------------------------------
    INSERT INTO dbo.Country(code, name)
    VALUES (@CountryCode, @CountryName);
    DECLARE @CountryId BIGINT = CONVERT(BIGINT, SCOPE_IDENTITY());

    INSERT INTO dbo.Competition(country_id, external_id, source_name, name, type)
    VALUES (@CountryId, @CompetitionExternalId, @CompetitionSourceName,
            @CompetitionName, @CompetitionType);
    DECLARE @CompetitionId BIGINT = CONVERT(BIGINT, SCOPE_IDENTITY());

    INSERT INTO dbo.CompetitionSeason(competition_id, season, external_season_id, is_active)
    VALUES (@CompetitionId, @Season, @ExternalSeasonId, 1);
    DECLARE @CompetitionSeasonId BIGINT = CONVERT(BIGINT, SCOPE_IDENTITY());

    ------------------------------------------------------------
-- STEP 8 - ADD MATCH SEASON FK AND BACKFILL
------------------------------------------------------------

    ALTER TABLE dbo.[Match]
        ADD competition_season_id BIGINT NULL;

-- Backfill all existing matches.
    EXEC sys.sp_executesql
         N'UPDATE dbo.[Match]
           SET competition_season_id = @SeasonId
           WHERE source_name = @SourceName;',
         N'@SeasonId BIGINT, @SourceName NVARCHAR(100)',
         @SeasonId = @CompetitionSeasonId,
         @SourceName = @CompetitionSourceName;

-- Check whether any match was not backfilled.
    DECLARE @MatchBackfillIncomplete BIT = 0;

    EXEC sys.sp_executesql
         N'SELECT @HasNull = CASE
             WHEN EXISTS (
                 SELECT 1
                 FROM dbo.[Match]
                 WHERE competition_season_id IS NULL
             )
             THEN 1 ELSE 0 END;',
         N'@HasNull BIT OUTPUT',
         @HasNull = @MatchBackfillIncomplete OUTPUT;

    IF @MatchBackfillIncomplete = 1
        THROW 51110, 'Match backfill incomplete.', 1;

-- Make the new column mandatory and add FK.
    EXEC sys.sp_executesql N'
    ALTER TABLE dbo.[Match]
        ALTER COLUMN competition_season_id BIGINT NOT NULL;

    ALTER TABLE dbo.[Match]
        ADD CONSTRAINT FK_Match_CompetitionSeason
        FOREIGN KEY (competition_season_id)
        REFERENCES dbo.CompetitionSeason(id);
';

    ------------------------------------------------------------
    -- STEP 9 - ADD SYNCRUN SEASON FK (HISTORICAL ROWS STAY NULL)
    ------------------------------------------------------------
    ALTER TABLE dbo.SyncRun
        ADD competition_season_id BIGINT NULL;

    EXEC sys.sp_executesql N'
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
            FOREIGN KEY (preferred_country_id) REFERENCES dbo.Country (id);

    ------------------------------------------------------------
    -- STEP 11 - INDEXES FROM ERD QUERY NEEDS
    ------------------------------------------------------------
    EXEC sys.sp_executesql N'
    CREATE INDEX IX_Match_CompetitionSeason_MatchTime
    ON dbo.[Match](competition_season_id, match_time);
';

    CREATE INDEX IX_Match_HomeTeam_MatchTime
        ON dbo.[Match] (home_team_id, match_time);

    CREATE INDEX IX_Match_AwayTeam_MatchTime
        ON dbo.[Match] (away_team_id, match_time);

    EXEC sys.sp_executesql N'
    CREATE INDEX IX_SyncRun_CompetitionSeason_StartedAt
    ON dbo.SyncRun(competition_season_id, started_at DESC);
';

    -- Existing IX_SyncRun_Status_EndedAt already covers this query pattern.

------------------------------------------------------------
-- STEP 12 - POST-MIGRATION VALIDATION
------------------------------------------------------------

-- 12.1 Verify all 380 matches are assigned to the new season.
    DECLARE @AssignedMatchCount BIGINT = 0;

    EXEC sys.sp_executesql
         N'SELECT @MatchCount = COUNT_BIG(*)
           FROM dbo.[Match]
           WHERE competition_season_id = @SeasonId;',
         N'@SeasonId BIGINT, @MatchCount BIGINT OUTPUT',
         @SeasonId = @CompetitionSeasonId,
         @MatchCount = @AssignedMatchCount OUTPUT;

    IF @AssignedMatchCount <> @ExpectedMatchCount
        THROW 51111,
            'Post-check failed: expected Match count is not assigned to the new season.',
            1;


-- 12.2 Verify Competition seed data.
    IF NOT EXISTS (
        SELECT 1
        FROM dbo.Competition
        WHERE id = @CompetitionId
          AND source_name = @CompetitionSourceName
          AND external_id = @CompetitionExternalId
          AND name = @CompetitionName
          AND type = @CompetitionType
          AND country_id = @CountryId
    )
        THROW 51112,
            'Post-check failed: Competition seed is incorrect.',
            1;


-- 12.3 Verify CompetitionSeason seed data.
    IF NOT EXISTS (
        SELECT 1
        FROM dbo.CompetitionSeason
        WHERE id = @CompetitionSeasonId
          AND competition_id = @CompetitionId
          AND season = @Season
          AND external_season_id IS NULL
          AND is_active = 1
    )
        THROW 51113,
            'Post-check failed: CompetitionSeason seed is incorrect.',
            1;


-- 12.4 Historical SyncRun rows must remain NULL.
    EXEC sys.sp_executesql N'
    IF EXISTS (
        SELECT 1
        FROM dbo.SyncRun
        WHERE competition_season_id IS NOT NULL
    )
        THROW 51114,
              ''Post-check failed: historical SyncRun rows should remain NULL.'',
              1;
';


-- 12.5 Verify all existing teams remain intact.
    IF (
           SELECT COUNT_BIG(*)
           FROM dbo.Team
       ) <> 20
        THROW 51115,
            'Post-check failed: Team count differs from expected baseline (20).',
            1;


-- 12.6 Verify Country seed data.
    IF NOT EXISTS (
        SELECT 1
        FROM dbo.Country
        WHERE id = @CountryId
          AND code = @CountryCode
          AND name = @CountryName
    )
        THROW 51116,
            'Post-check failed: Country seed is incorrect.',
            1;


-- 12.7 Verify every Match has a valid CompetitionSeason reference.
    DECLARE @InvalidMatchSeasonReference BIT = 0;

    EXEC sys.sp_executesql
         N'SELECT @HasInvalidReference = CASE
             WHEN EXISTS (
                 SELECT 1
                 FROM dbo.[Match] m
                 LEFT JOIN dbo.CompetitionSeason cs
                     ON cs.id = m.competition_season_id
                 WHERE cs.id IS NULL
             )
             THEN 1 ELSE 0 END;',
         N'@HasInvalidReference BIT OUTPUT',
         @HasInvalidReference = @InvalidMatchSeasonReference OUTPUT;

    IF @InvalidMatchSeasonReference = 1
        THROW 51117,
            'Post-check failed: Match contains an invalid CompetitionSeason reference.',
            1;


    PRINT 'All post-migration validation checks passed.';

    COMMIT TRANSACTION;

    PRINT 'Competition migration completed successfully.';
    PRINT 'Verify Java deployment before restarting sync.';