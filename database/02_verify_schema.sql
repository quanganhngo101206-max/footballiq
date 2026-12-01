/*
    FOOTBALL IQ - DATABASE SCHEMA VERIFICATION
    Baseline: ERD_Data_Direction_Revision4_reviewed.md
    Target: SQL Server / FOOTBALL_IQ

    Purpose:
      - Read-only verification of the 9 expected tables.
      - Verify expected columns, data types and NULL rules.
      - Verify named PK/UQ/FK/CHECK constraints and query indexes.
      - Report disabled or untrusted constraints and basic data anomalies.

    This script does NOT create, alter, update or delete database objects/data.
    Run after the schema creation scripts and all applicable migrations.
*/

USE [FOOTBALL_IQ];
GO
SET NOCOUNT ON;

------------------------------------------------------------
-- 0. DATABASE GUARD
------------------------------------------------------------
IF DB_NAME() <> N'FOOTBALL_IQ'
    THROW 51200, 'Wrong database. Expected FOOTBALL_IQ.', 1;

SELECT DB_NAME() AS verified_database, N'READ-ONLY' AS script_mode;

------------------------------------------------------------
-- 1. EXPECTED TABLES (9 ENTITIES IN ERD REVISION 4)
------------------------------------------------------------
DECLARE @ExpectedTables TABLE
                        (
                            table_name SYSNAME PRIMARY KEY
                        );

INSERT INTO @ExpectedTables(table_name)
VALUES (N'users'),
       (N'Team'),
       (N'Match'),
       (N'FollowedTeam'),
       (N'FollowedCompetition'),
       (N'AIAnalysisVersion'),
       (N'SyncRun'),
       (N'Country'),
       (N'Competition'),
       (N'CompetitionSeason');

SELECT e.table_name,
       CASE WHEN t.object_id IS NULL THEN N'MISSING' ELSE N'EXISTS' END AS table_status
FROM @ExpectedTables e
         LEFT JOIN sys.tables t
                   ON t.schema_id = SCHEMA_ID(N'dbo')
                       AND t.name = e.table_name
ORDER BY e.table_name;

IF EXISTS
    (SELECT 1
     FROM @ExpectedTables e
     WHERE OBJECT_ID(N'dbo.' + e.table_name, N'U') IS NULL)
    THROW 51201, 'One or more expected tables are missing. Stop before column/constraint checks.', 1;

------------------------------------------------------------
-- 2. EXPECTED COLUMNS, TYPES AND NULLABILITY
-- expected_max_length uses SQL Server sys.columns byte units.
-- -1 means MAX. NULL expected means not checked for that attribute.
------------------------------------------------------------
DECLARE @ExpectedColumns TABLE
                         (
                             table_name          SYSNAME  NOT NULL,
                             column_name         SYSNAME  NOT NULL,
                             expected_type       SYSNAME  NOT NULL,
                             expected_max_length SMALLINT NULL,
                             expected_nullable   BIT      NOT NULL,
                             expected_identity   BIT      NOT NULL,
                             PRIMARY KEY (table_name, column_name)
                         );

INSERT INTO @ExpectedColumns
(table_name, column_name, expected_type, expected_max_length, expected_nullable, expected_identity)
VALUES
-- users
(N'users', N'id', N'BIGINT', 8, 0, 1),
(N'users', N'email', N'NVARCHAR', 508, 0, 0),
(N'users', N'password_hash', N'NVARCHAR', 510, 0, 0),
(N'users', N'role', N'VARCHAR', 10, 0, 0),
(N'users', N'enabled', N'BIT', 1, 0, 0),
(N'users', N'preferred_country_id', N'BIGINT', 8, 1, 0),
(N'users', N'preferred_language', N'NVARCHAR', 20, 0, 0),
(N'users', N'timezone', N'NVARCHAR', 128, 0, 0),
-- Team
(N'Team', N'id', N'BIGINT', 8, 0, 1),
(N'Team', N'external_id', N'NVARCHAR', 200, 0, 0),
(N'Team', N'source_name', N'NVARCHAR', 200, 0, 0),
(N'Team', N'name', N'NVARCHAR', 400, 0, 0),
(N'Team', N'last_synced_at', N'DATETIME2', 8, 0, 0),
(N'Team', N'content_changed_at', N'DATETIME2', 8, 0, 0),
-- Match
(N'Match', N'id', N'BIGINT', 8, 0, 1),
(N'Match', N'external_id', N'NVARCHAR', 200, 0, 0),
(N'Match', N'source_name', N'NVARCHAR', 200, 0, 0),
(N'Match', N'competition_season_id', N'BIGINT', 8, 0, 0),
(N'Match', N'home_team_id', N'BIGINT', 8, 0, 0),
(N'Match', N'away_team_id', N'BIGINT', 8, 0, 0),
(N'Match', N'match_time', N'DATETIME2', 8, 0, 0),
(N'Match', N'match_time_known', N'BIT', 1, 0, 0),
(N'Match', N'status', N'VARCHAR', 30, 0, 0),
(N'Match', N'home_score', N'INT', 4, 1, 0),
(N'Match', N'away_score', N'INT', 4, 1, 0),
(N'Match', N'duration_minutes', N'INT', 4, 1, 0),
(N'Match', N'last_synced_at', N'DATETIME2', 8, 0, 0),
(N'Match', N'content_changed_at', N'DATETIME2', 8, 0, 0),
-- FollowedTeam
(N'FollowedTeam', N'id', N'BIGINT', 8, 0, 1),
(N'FollowedTeam', N'user_id', N'BIGINT', 8, 0, 0),
(N'FollowedTeam', N'team_id', N'BIGINT', 8, 0, 0),
(N'FollowedTeam', N'created_at', N'DATETIME2', 8, 0, 0),
-- FollowedCompetition
(N'FollowedCompetition', N'id', N'BIGINT', 8, 0, 1),
(N'FollowedCompetition', N'user_id', N'BIGINT', 8, 0, 0),
(N'FollowedCompetition', N'competition_id', N'BIGINT', 8, 0, 0),
(N'FollowedCompetition', N'created_at', N'DATETIME2', 8, 0, 0),
-- AIAnalysisVersion
(N'AIAnalysisVersion', N'id', N'BIGINT', 8, 0, 1),
(N'AIAnalysisVersion', N'match_id', N'BIGINT', 8, 0, 0),
(N'AIAnalysisVersion', N'content', N'NVARCHAR', -1, 0, 0),
(N'AIAnalysisVersion', N'input_snapshot', N'NVARCHAR', -1, 0, 0),
(N'AIAnalysisVersion', N'ai_provider', N'NVARCHAR', 200, 0, 0),
(N'AIAnalysisVersion', N'is_current', N'BIT', 1, 0, 0),
(N'AIAnalysisVersion', N'created_at', N'DATETIME2', 8, 0, 0),
-- SyncRun
(N'SyncRun', N'id', N'BIGINT', 8, 0, 1),
(N'SyncRun', N'competition_season_id', N'BIGINT', 8, 1, 0),
(N'SyncRun', N'source_name', N'NVARCHAR', 200, 0, 0),
(N'SyncRun', N'status', N'VARCHAR', 30, 0, 0),
(N'SyncRun', N'started_at', N'DATETIME2', 8, 0, 0),
(N'SyncRun', N'ended_at', N'DATETIME2', 8, 1, 0),
(N'SyncRun', N'total_records', N'INT', 4, 1, 0),
(N'SyncRun', N'processed_records', N'INT', 4, 0, 0),
(N'SyncRun', N'failed_records', N'INT', 4, 0, 0),
(N'SyncRun', N'error_summary', N'NVARCHAR', -1, 1, 0),
-- Country
(N'Country', N'id', N'BIGINT', 8, 0, 1),
(N'Country', N'code', N'CHAR', 2, 0, 0),
(N'Country', N'name', N'NVARCHAR', 200, 0, 0),
-- Competition
(N'Competition', N'id', N'BIGINT', 8, 0, 1),
(N'Competition', N'country_id', N'BIGINT', 8, 1, 0),
(N'Competition', N'external_id', N'NVARCHAR', 200, 0, 0),
(N'Competition', N'source_name', N'NVARCHAR', 200, 0, 0),
(N'Competition', N'name', N'NVARCHAR', 400, 0, 0),
(N'Competition', N'type', N'VARCHAR', 30, 0, 0),
(N'Competition', N'country_code', N'NVARCHAR', 6, 1, 0),
(N'Competition', N'free_tier_available', N'BIT', 1, 1, 0),
-- CompetitionSeason
(N'CompetitionSeason', N'id', N'BIGINT', 8, 0, 1),
(N'CompetitionSeason', N'competition_id', N'BIGINT', 8, 0, 0),
(N'CompetitionSeason', N'season', N'NVARCHAR', 60, 0, 0),
(N'CompetitionSeason', N'external_season_id', N'NVARCHAR', 200, 1, 0),
(N'CompetitionSeason', N'start_date', N'DATE', 3, 1, 0),
(N'CompetitionSeason', N'end_date', N'DATE', 3, 1, 0),
(N'CompetitionSeason', N'is_active', N'BIT', 1, 0, 0);

SELECT e.table_name,
       e.column_name,
       e.expected_type,
       TYPE_NAME(c.user_type_id)                                      AS actual_type,
       e.expected_max_length,
       c.max_length                                                   AS actual_max_length,
       e.expected_nullable,
       c.is_nullable                                                  AS actual_nullable,
       e.expected_identity,
       CONVERT(BIT, CASE WHEN ic.column_id IS NULL THEN 0 ELSE 1 END) AS actual_identity,
       CASE
           WHEN t.object_id IS NULL THEN N'TABLE MISSING'
           WHEN c.column_id IS NULL THEN N'COLUMN MISSING'
           WHEN TYPE_NAME(c.user_type_id) COLLATE DATABASE_DEFAULT
                    <> e.expected_type COLLATE DATABASE_DEFAULT
               OR (e.expected_max_length IS NOT NULL AND c.max_length <> e.expected_max_length)
               OR c.is_nullable <> e.expected_nullable
               OR CONVERT(BIT, CASE WHEN ic.column_id IS NULL THEN 0 ELSE 1 END) <> e.expected_identity
               THEN N'MISMATCH'
           ELSE N'OK'
           END                                                        AS verification_status
FROM @ExpectedColumns e
         LEFT JOIN sys.tables t
                   ON t.schema_id = SCHEMA_ID(N'dbo')
                       AND t.name COLLATE DATABASE_DEFAULT = e.table_name COLLATE DATABASE_DEFAULT

         LEFT JOIN sys.columns c
                   ON c.object_id = t.object_id
                       AND c.name COLLATE DATABASE_DEFAULT = e.column_name COLLATE DATABASE_DEFAULT
         LEFT JOIN sys.identity_columns ic
                   ON ic.object_id = c.object_id
                       AND ic.column_id = c.column_id
ORDER BY e.table_name, c.column_id, e.column_name;

------------------------------------------------------------
-- 3. EXPECTED NAMED CONSTRAINTS
------------------------------------------------------------
DECLARE @ExpectedConstraints TABLE
                             (
                                 table_name      SYSNAME NOT NULL,
                                 constraint_name SYSNAME NOT NULL,
                                 expected_type   CHAR(2) NOT NULL,
                                 PRIMARY KEY (table_name, constraint_name)
                             );

INSERT INTO @ExpectedConstraints(table_name, constraint_name, expected_type)
VALUES (N'users', N'PK_users', 'PK'),
       (N'users', N'UQ_users_email', 'UQ'),
       (N'users', N'CK_users_role', 'C'),
       (N'Team', N'PK_Team', 'PK'),
       (N'Team', N'UQ_Team_Source_External', 'UQ'),
       (N'Match', N'PK_Match', 'PK'),
       (N'Match', N'UQ_Match_Source_External', 'UQ'),
       (N'Match', N'CK_Match_DifferentTeams', 'C'),
       (N'Match', N'CK_Match_Scores', 'C'),
       (N'Match', N'CK_Match_Duration', 'C'),
       (N'Match', N'FK_Match_HomeTeam', 'F'),
       (N'Match', N'FK_Match_AwayTeam', 'F'),
       (N'Match', N'FK_Match_CompetitionSeason', 'F'),
       (N'FollowedTeam', N'PK_FollowedTeam', 'PK'),
       (N'FollowedTeam', N'FK_FollowedTeam_User', 'F'),
       (N'FollowedTeam', N'FK_FollowedTeam_Team', 'F'),
       (N'FollowedTeam', N'UQ_FollowedTeam_User_Team', 'UQ'),
       (N'AIAnalysisVersion', N'PK_AIAnalysisVersion', 'PK'),
       (N'AIAnalysisVersion', N'FK_AIAnalysisVersion_Match', 'F'),
       (N'AIAnalysisVersion', N'CK_AIAnalysisVersion_Content_JSON', 'C'),
       (N'AIAnalysisVersion', N'CK_AIAnalysisVersion_Snapshot_JSON', 'C'),
       (N'SyncRun', N'PK_SyncRun', 'PK'),
       (N'SyncRun', N'FK_SyncRun_CompetitionSeason', 'F'),
       (N'SyncRun', N'CK_SyncRun_Status', 'C'),
       (N'SyncRun', N'CK_SyncRun_EndedAt', 'C'),
       (N'SyncRun', N'CK_SyncRun_TotalRecords', 'C'),
       (N'SyncRun', N'CK_SyncRun_ProcessedRecords', 'C'),
       (N'SyncRun', N'CK_SyncRun_FailedRecords', 'C'),
       (N'Country', N'PK_Country', 'PK'),
       (N'Country', N'UQ_Country_code', 'UQ'),
       (N'Competition', N'PK_Competition', 'PK'),
       (N'Competition', N'FK_Competition_Country', 'F'),
       (N'Competition', N'CK_Competition_type', 'C'),
       (N'CompetitionSeason', N'PK_CompetitionSeason', 'PK'),
       (N'CompetitionSeason', N'FK_CompetitionSeason_Competition', 'F'),
       (N'CompetitionSeason', N'UQ_CompetitionSeason_Competition_Season', 'UQ'),
       (N'users', N'FK_users_Country', 'F');

SELECT e.table_name,
       e.constraint_name,
       e.expected_type,
       o.type  AS actual_type,
       CASE
           WHEN e.expected_type = 'F' THEN fk.is_disabled
           WHEN e.expected_type = 'C' THEN cc.is_disabled
           ELSE CONVERT(BIT, 0)
           END AS is_disabled,
       CASE
           WHEN e.expected_type = 'F' THEN fk.is_not_trusted
           WHEN e.expected_type = 'C' THEN cc.is_not_trusted
           ELSE CONVERT(BIT, 0)
           END AS is_not_trusted,
       CASE
           WHEN o.object_id IS NULL THEN N'MISSING'
           WHEN o.type COLLATE DATABASE_DEFAULT
               <> e.expected_type COLLATE DATABASE_DEFAULT
               THEN N'TYPE MISMATCH'
           WHEN e.expected_type = 'F' AND fk.is_disabled = 1 THEN N'DISABLED'
           WHEN e.expected_type = 'C' AND cc.is_disabled = 1 THEN N'DISABLED'
           WHEN e.expected_type = 'F' AND fk.is_not_trusted = 1 THEN N'UNTRUSTED'
           WHEN e.expected_type = 'C' AND cc.is_not_trusted = 1 THEN N'UNTRUSTED'
           ELSE N'OK'
           END AS verification_status
FROM @ExpectedConstraints e
         LEFT JOIN sys.objects o
                   ON o.schema_id = SCHEMA_ID(N'dbo')
                       AND o.name COLLATE DATABASE_DEFAULT = e.constraint_name COLLATE DATABASE_DEFAULT
                       AND o.parent_object_id = OBJECT_ID(N'dbo.' + e.table_name)
         LEFT JOIN sys.foreign_keys fk
                   ON fk.object_id = o.object_id
         LEFT JOIN sys.check_constraints cc
                   ON cc.object_id = o.object_id
ORDER BY e.table_name, e.expected_type, e.constraint_name;

------------------------------------------------------------
-- 4. EXPECTED INDEXES (INCLUDING UNIQUE/FILTERED INDEXES)
------------------------------------------------------------
DECLARE @ExpectedIndexes TABLE
                         (
                             table_name      SYSNAME NOT NULL,
                             index_name      SYSNAME NOT NULL,
                             expected_unique BIT     NOT NULL,
                             expected_filter BIT     NOT NULL,
                             PRIMARY KEY (table_name, index_name)
                         );

INSERT INTO @ExpectedIndexes(table_name, index_name, expected_unique, expected_filter)
VALUES (N'Match', N'IX_Match_MatchTime', 0, 0),
       (N'Match', N'IX_Match_HomeTeam', 0, 0),
       (N'Match', N'IX_Match_AwayTeam', 0, 0),
       (N'Match', N'IX_Match_CompetitionSeason_MatchTime', 0, 0),
       (N'Match', N'IX_Match_HomeTeam_MatchTime', 0, 0),
       (N'Match', N'IX_Match_AwayTeam_MatchTime', 0, 0),
       (N'AIAnalysisVersion', N'IX_AIAnalysisVersion_Match_CreatedAt', 0, 0),
       (N'AIAnalysisVersion', N'UX_AIAnalysisVersion_Current', 1, 1),
       (N'SyncRun', N'IX_SyncRun_Status_EndedAt', 0, 0),
       (N'SyncRun', N'IX_SyncRun_CompetitionSeason_StartedAt', 0, 0),
       (N'Competition', N'UX_Competition_Source_External', 1, 0),
       (N'CompetitionSeason', N'UX_CompetitionSeason_Active', 1, 1),
       (N'users', N'UQ_users_email', 1, 0),
       (N'Team', N'UQ_Team_Source_External', 1, 0),
       (N'Match', N'UQ_Match_Source_External', 1, 0),
       (N'FollowedTeam', N'UQ_FollowedTeam_User_Team', 1, 0),
       (N'Country', N'UQ_Country_code', 1, 0),
       (N'CompetitionSeason', N'UQ_CompetitionSeason_Competition_Season', 1, 0);

SELECT e.table_name,
       e.index_name,
       e.expected_unique,
       i.is_unique  AS actual_unique,
       e.expected_filter,
       i.has_filter AS actual_has_filter,
       i.is_disabled,
       i.filter_definition,
       CASE
           WHEN i.index_id IS NULL THEN N'MISSING'
           WHEN i.is_disabled = 1 THEN N'DISABLED'
           WHEN i.is_unique <> e.expected_unique OR i.has_filter <> e.expected_filter THEN N'MISMATCH'
           ELSE N'OK'
           END      AS verification_status
FROM @ExpectedIndexes e
         LEFT JOIN sys.tables t
                   ON t.schema_id = SCHEMA_ID(N'dbo')
                       AND t.name COLLATE DATABASE_DEFAULT = e.table_name COLLATE DATABASE_DEFAULT
         LEFT JOIN sys.indexes i
                   ON i.object_id = t.object_id
                       AND i.name COLLATE DATABASE_DEFAULT = e.index_name COLLATE DATABASE_DEFAULT
ORDER BY e.table_name, e.index_name;

-- Actual key-column order for every non-heap index in the 9 tables.
SELECT OBJECT_NAME(i.object_id) AS table_name,
       i.name                   AS index_name,
       i.is_unique,
       i.has_filter,
       i.filter_definition,
       STUFF
       (
               (SELECT N', ' + QUOTENAME(c.name)
                FROM sys.index_columns ic
                         JOIN sys.columns c
                              ON c.object_id = ic.object_id
                                  AND c.column_id = ic.column_id
                WHERE ic.object_id = i.object_id
                  AND ic.index_id = i.index_id
                  AND ic.key_ordinal > 0
                ORDER BY ic.key_ordinal
                FOR XML PATH(N''), TYPE).value(N'.', N'NVARCHAR(MAX)'),
               1, 2, N''
       )                        AS key_columns
FROM sys.indexes i
WHERE i.object_id IN
      (SELECT OBJECT_ID(N'dbo.' + table_name)
       FROM @ExpectedTables)
  AND i.index_id > 0
  AND i.is_hypothetical = 0
ORDER BY table_name, index_name;

------------------------------------------------------------
-- 5. FOREIGN KEY MAPPING DETAILS
------------------------------------------------------------
SELECT OBJECT_NAME(fk.parent_object_id)     AS child_table,
       pc.name                              AS child_column,
       fk.name                              AS foreign_key_name,
       OBJECT_NAME(fk.referenced_object_id) AS referenced_table,
       rc.name                              AS referenced_column,
       fk.is_disabled,
       fk.is_not_trusted
FROM sys.foreign_keys fk
         JOIN sys.foreign_key_columns fkc
              ON fkc.constraint_object_id = fk.object_id
         JOIN sys.columns pc
              ON pc.object_id = fkc.parent_object_id
                  AND pc.column_id = fkc.parent_column_id
         JOIN sys.columns rc
              ON rc.object_id = fkc.referenced_object_id
                  AND rc.column_id = fkc.referenced_column_id
WHERE fk.schema_id = SCHEMA_ID(N'dbo')
ORDER BY child_table, foreign_key_name, fkc.constraint_column_id;

------------------------------------------------------------
-- 6. DATA ANOMALIES THAT SHOULD NOT EXIST AFTER MIGRATION
-- These queries are read-only. Zero rows / zero counts are expected.
------------------------------------------------------------
SELECT COUNT_BIG(*) AS matches_with_null_competition_season_id
FROM dbo.[Match]
WHERE competition_season_id IS NULL;

SELECT COUNT_BIG(*) AS matches_with_invalid_competition_season_reference
FROM dbo.[Match] m
         LEFT JOIN dbo.CompetitionSeason cs
                   ON cs.id = m.competition_season_id
WHERE cs.id IS NULL;

SELECT COUNT_BIG(*) AS matches_with_invalid_home_team_reference
FROM dbo.[Match] m
         LEFT JOIN dbo.Team t
                   ON t.id = m.home_team_id
WHERE t.id IS NULL;

SELECT COUNT_BIG(*) AS matches_with_invalid_away_team_reference
FROM dbo.[Match] m
         LEFT JOIN dbo.Team t
                   ON t.id = m.away_team_id
WHERE t.id IS NULL;

SELECT COUNT_BIG(*) AS users_with_invalid_preferred_country_reference
FROM dbo.users u
         LEFT JOIN dbo.Country c
                   ON c.id = u.preferred_country_id
WHERE u.preferred_country_id IS NOT NULL
  AND c.id IS NULL;

SELECT COUNT_BIG(*) AS syncruns_with_invalid_competition_season_reference
FROM dbo.SyncRun sr
         LEFT JOIN dbo.CompetitionSeason cs
                   ON cs.id = sr.competition_season_id
WHERE sr.competition_season_id IS NOT NULL
  AND cs.id IS NULL;

SELECT COUNT_BIG(*) AS ai_rows_with_invalid_content_json
FROM dbo.AIAnalysisVersion
WHERE ISJSON(content) <> 1;

SELECT COUNT_BIG(*) AS ai_rows_with_invalid_input_snapshot_json
FROM dbo.AIAnalysisVersion
WHERE ISJSON(input_snapshot) <> 1;

SELECT match_id, COUNT_BIG(*) AS current_version_count
FROM dbo.AIAnalysisVersion
WHERE is_current = 1
GROUP BY match_id
HAVING COUNT_BIG(*) > 1;

SELECT competition_id, COUNT_BIG(*) AS active_season_count
FROM dbo.CompetitionSeason
WHERE is_active = 1
GROUP BY competition_id
HAVING COUNT_BIG(*) > 1;

PRINT 'Schema verification queries completed. Review every MISSING, MISMATCH, DISABLED, UNTRUSTED result and every non-zero anomaly count.';
GO
