/*
    FOOTBALL IQ
    ADD USER PERSONALIZATION FIELDS

    Adds preferred_language and timezone columns to users table.
    Existing users will receive default values:
      - preferred_language = 'en'
      - timezone = 'Asia/Ho_Chi_Minh'

    Safe to run more than once (checks column existence before adding).
*/

USE FOOTBALL_IQ;
GO

SET XACT_ABORT ON;
BEGIN TRANSACTION;

IF COL_LENGTH(N'dbo.users', N'preferred_language') IS NULL
BEGIN
    ALTER TABLE dbo.users
        ADD preferred_language NVARCHAR(10) NOT NULL
            CONSTRAINT DF_users_preferred_language DEFAULT ('en');
END;

IF COL_LENGTH(N'dbo.users', N'timezone') IS NULL
BEGIN
    ALTER TABLE dbo.users
        ADD timezone NVARCHAR(64) NOT NULL
            CONSTRAINT DF_users_timezone DEFAULT ('Asia/Ho_Chi_Minh');
END;

COMMIT TRANSACTION;
GO