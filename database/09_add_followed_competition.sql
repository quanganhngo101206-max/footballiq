/*
    FOOTBALL IQ
    ADD FOLLOWED COMPETITION TABLE

    Creates FollowedCompetition table to store user's followed competitions.
    Each user can follow a competition only once (unique constraint on user_id + competition_id).
*/

USE FOOTBALL_IQ;
GO

SET XACT_ABORT ON;
BEGIN TRANSACTION;

IF OBJECT_ID(N'dbo.FollowedCompetition', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.FollowedCompetition
    (
        id          BIGINT IDENTITY(1,1) NOT NULL,
        user_id     BIGINT               NOT NULL,
        competition_id BIGINT            NOT NULL,
        created_at  DATETIME2            NOT NULL
            CONSTRAINT DF_FollowedCompetition_created_at DEFAULT SYSUTCDATETIME(),

        CONSTRAINT PK_FollowedCompetition PRIMARY KEY (id),

        CONSTRAINT FK_FollowedCompetition_User
            FOREIGN KEY (user_id) REFERENCES dbo.users(id),

        CONSTRAINT FK_FollowedCompetition_Competition
            FOREIGN KEY (competition_id) REFERENCES dbo.Competition(id),

        CONSTRAINT UQ_FollowedCompetition_User_Competition
            UNIQUE (user_id, competition_id)
    );
END;

COMMIT TRANSACTION;
GO