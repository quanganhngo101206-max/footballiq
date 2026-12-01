/*
    Stores provider lineups and player image URLs for match detail pages.
    Safe to run more than once. Existing match and analysis data is unchanged.
*/

USE FOOTBALL_IQ;
GO

SET XACT_ABORT ON;
BEGIN TRANSACTION;

IF OBJECT_ID(N'dbo.MatchLineupCache', N'U') IS NULL
BEGIN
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
END;

COMMIT TRANSACTION;
GO
