/*
    Tracks whether the provider supplied an exact kickoff time.
    Existing matches default to known; this migration does not alter match data.
    Safe to run more than once.
*/

USE FOOTBALL_IQ;
GO

SET XACT_ABORT ON;
BEGIN TRANSACTION;

IF COL_LENGTH(N'dbo.Match', N'match_time_known') IS NULL
BEGIN
    ALTER TABLE dbo.[Match]
        ADD match_time_known BIT NOT NULL
            CONSTRAINT DF_Match_MatchTimeKnown DEFAULT (1);
END;

COMMIT TRANSACTION;
GO
