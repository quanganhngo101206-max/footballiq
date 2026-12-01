/*
    FOOTBALL IQ
    STEP 0 - VERIFY DATABASE BEFORE COMPETITION MIGRATION

    Purpose:
    - Inspect existing Match, SyncRun, Team data.
    - Verify source_name distribution.
    - Check NULL values.
    - Check whether migration columns/tables already exist.

    IMPORTANT:
    This script is READ-ONLY.
*/

SET NOCOUNT ON;

PRINT '===== STEP 0.1 - MATCH SOURCE DISTRIBUTION =====';

SELECT
    source_name,
    COUNT_BIG(*) AS total_records
FROM dbo.[Match]
GROUP BY source_name
ORDER BY source_name;


PRINT '===== STEP 0.2 - MATCH NULL CHECK =====';

SELECT
    COUNT_BIG(*) AS total_matches,
    SUM(CASE WHEN source_name IS NULL THEN 1 ELSE 0 END)
                 AS null_source_name,
    SUM(CASE WHEN external_id IS NULL THEN 1 ELSE 0 END)
                 AS null_external_id,
    SUM(CASE WHEN match_time IS NULL THEN 1 ELSE 0 END)
                 AS null_match_time
FROM dbo.[Match];


PRINT '===== STEP 0.3 - SYNCRUN SOURCE DISTRIBUTION =====';

SELECT
    source_name,
    COUNT_BIG(*) AS total_records
FROM dbo.SyncRun
GROUP BY source_name
ORDER BY source_name;


PRINT '===== STEP 0.4 - SYNCRUN STATUS DISTRIBUTION =====';

SELECT
    status,
    COUNT_BIG(*) AS total_records
FROM dbo.SyncRun
GROUP BY status
ORDER BY status;


PRINT '===== STEP 0.5 - SYNCRUN NULL CHECK =====';

SELECT
    COUNT_BIG(*) AS total_sync_runs,
    SUM(CASE WHEN source_name IS NULL THEN 1 ELSE 0 END)
                 AS null_source_name,
    SUM(CASE WHEN started_at IS NULL THEN 1 ELSE 0 END)
                 AS null_started_at
FROM dbo.SyncRun;


PRINT '===== STEP 0.6 - TEAM SOURCE DISTRIBUTION =====';

SELECT
    source_name,
    COUNT_BIG(*) AS total_records
FROM dbo.Team
GROUP BY source_name
ORDER BY source_name;


PRINT '===== STEP 0.7 - TEAM NULL CHECK =====';

SELECT
    COUNT_BIG(*) AS total_teams,
    SUM(CASE WHEN source_name IS NULL THEN 1 ELSE 0 END)
                 AS null_source_name,
    SUM(CASE WHEN external_id IS NULL THEN 1 ELSE 0 END)
                 AS null_external_id
FROM dbo.Team;


PRINT '===== STEP 0.8 - EXISTING MIGRATION TABLES =====';

SELECT
    t.name AS table_name
FROM sys.tables t
WHERE t.name IN (
                 'Country',
                 'Competition',
                 'CompetitionSeason'
    )
ORDER BY t.name;


PRINT '===== STEP 0.9 - EXISTING MIGRATION COLUMNS =====';

SELECT
    TABLE_NAME,
    COLUMN_NAME,
    DATA_TYPE,
    IS_NULLABLE
FROM INFORMATION_SCHEMA.COLUMNS
WHERE
    (TABLE_NAME = 'Match'
        AND COLUMN_NAME = 'competition_season_id')
   OR
    (TABLE_NAME = 'SyncRun'
        AND COLUMN_NAME = 'competition_season_id')
   OR
    (TABLE_NAME = 'users'
        AND COLUMN_NAME = 'preferred_country_id')
ORDER BY TABLE_NAME, COLUMN_NAME;


PRINT '===== STEP 0.10 - USER TABLE CHECK =====';

SELECT
    COUNT_BIG(*) AS total_users
FROM dbo.users;


PRINT '===== STEP 0 COMPLETED =====';

SELECT
    status,
    COUNT_BIG(*) AS total_matches,
    MIN(match_time) AS earliest_match,
    MAX(match_time) AS latest_match
FROM dbo.[Match]
GROUP BY status
ORDER BY status;