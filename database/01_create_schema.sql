USE FOOTBALL_IQ;
GO

-- 1. USERS
CREATE TABLE users (
                       id BIGINT IDENTITY(1,1) NOT NULL,
                       email NVARCHAR(254) NOT NULL,
                       password_hash NVARCHAR(255) NOT NULL,
                       role VARCHAR(10) NOT NULL
                           CONSTRAINT DF_users_role DEFAULT 'USER',
                       enabled BIT NOT NULL
                           CONSTRAINT DF_users_enabled DEFAULT 1,

                       CONSTRAINT PK_users PRIMARY KEY (id),
                       CONSTRAINT UQ_users_email UNIQUE (email),
                       CONSTRAINT CK_users_role CHECK (role IN ('USER', 'ADMIN'))
);
GO

-- 2. TEAM
CREATE TABLE Team (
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
GO

-- 3. MATCH
CREATE TABLE [Match] (
                         id BIGINT IDENTITY(1,1) NOT NULL,
    external_id NVARCHAR(100) NOT NULL,
    source_name NVARCHAR(100) NOT NULL,
    home_team_id BIGINT NOT NULL,
    away_team_id BIGINT NOT NULL,
    match_time DATETIME2 NOT NULL,
    status VARCHAR(30) NOT NULL,
    home_score INT NULL,
    away_score INT NULL,
    duration_minutes INT NULL,
    last_synced_at DATETIME2 NOT NULL,
    content_changed_at DATETIME2 NOT NULL,

    CONSTRAINT PK_Match PRIMARY KEY (id),
    CONSTRAINT UQ_Match_Source_External
    UNIQUE (source_name, external_id),

    CONSTRAINT FK_Match_HomeTeam
    FOREIGN KEY (home_team_id) REFERENCES Team(id),

    CONSTRAINT FK_Match_AwayTeam
    FOREIGN KEY (away_team_id) REFERENCES Team(id),

    CONSTRAINT CK_Match_DifferentTeams
    CHECK (home_team_id <> away_team_id),

    CONSTRAINT CK_Match_Scores CHECK (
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
GO

-- 4. FOLLOWED TEAM
CREATE TABLE FollowedTeam (
                              id BIGINT IDENTITY(1,1) NOT NULL,
                              user_id BIGINT NOT NULL,
                              team_id BIGINT NOT NULL,
                              created_at DATETIME2 NOT NULL
                                  CONSTRAINT DF_FollowedTeam_created_at DEFAULT SYSUTCDATETIME(),

                              CONSTRAINT PK_FollowedTeam PRIMARY KEY (id),

                              CONSTRAINT FK_FollowedTeam_User
                                  FOREIGN KEY (user_id) REFERENCES users(id),

                              CONSTRAINT FK_FollowedTeam_Team
                                  FOREIGN KEY (team_id) REFERENCES Team(id),

                              CONSTRAINT UQ_FollowedTeam_User_Team
                                  UNIQUE (user_id, team_id)
);
GO

-- 5. AI ANALYSIS VERSION
CREATE TABLE AIAnalysisVersion (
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
                                       FOREIGN KEY (match_id) REFERENCES [Match](id),

                                   CONSTRAINT CK_AIAnalysisVersion_Content_JSON
                                       CHECK (ISJSON(content) = 1),

                                   CONSTRAINT CK_AIAnalysisVersion_Snapshot_JSON
                                       CHECK (ISJSON(input_snapshot) = 1)
);
GO

CREATE UNIQUE INDEX UX_AIAnalysisVersion_Current
    ON AIAnalysisVersion(match_id)
    WHERE is_current = 1;
GO
-- 6. SYNC RUN
CREATE TABLE SyncRun (
                         id BIGINT IDENTITY(1,1) NOT NULL,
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

                         CONSTRAINT CK_SyncRun_Status
                             CHECK (status IN ('RUNNING', 'SUCCESS', 'PARTIAL_SUCCESS', 'FAILED')),

                         CONSTRAINT CK_SyncRun_EndedAt CHECK (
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
GO

-- INDEXES
CREATE INDEX IX_Match_MatchTime
    ON [Match](match_time);
GO

CREATE INDEX IX_Match_HomeTeam
    ON [Match](home_team_id);
GO

CREATE INDEX IX_Match_AwayTeam
    ON [Match](away_team_id);
GO

CREATE INDEX IX_AIAnalysisVersion_Match_CreatedAt
    ON AIAnalysisVersion(match_id, created_at DESC);
GO

CREATE INDEX IX_SyncRun_Status_EndedAt
    ON SyncRun(status, ended_at DESC);
GO