/*
    Adds provider catalog metadata to an existing FOOTBALL_IQ database.
    Safe to run more than once; does not delete competitions, seasons, or matches.
*/

USE FOOTBALL_IQ;
GO

SET XACT_ABORT ON;
BEGIN TRANSACTION;

IF COL_LENGTH(N'dbo.Competition', N'country_code') IS NULL
BEGIN
    ALTER TABLE dbo.Competition ADD country_code NVARCHAR(3) NULL;
END;

IF COL_LENGTH(N'dbo.Competition', N'free_tier_available') IS NULL
BEGIN
    ALTER TABLE dbo.Competition ADD free_tier_available BIT NULL;
END;

IF OBJECT_ID(N'dbo.CK_Competition_type', N'C') IS NOT NULL
BEGIN
    ALTER TABLE dbo.Competition DROP CONSTRAINT CK_Competition_type;
END;

ALTER TABLE dbo.Competition WITH CHECK
ADD CONSTRAINT CK_Competition_type CHECK
(
    type IN
    (
        'DOMESTIC_LEAGUE',
        'DOMESTIC_CUP',
        'CONTINENTAL',
        'INTERNATIONAL',
        'UNKNOWN'
    )
);

COMMIT TRANSACTION;
GO
