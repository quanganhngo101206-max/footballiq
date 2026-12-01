SET XACT_ABORT ON;

BEGIN TRY
BEGIN TRANSACTION;

    -- 1. Kiểm tra bảng tồn tại
    IF OBJECT_ID('dbo.AIAnalysisVersion', 'U') IS NULL
        THROW 51000, 'AIAnalysisVersion table does not exist.', 1;

    -- 2. Chỉ migration khi bảng chưa có dữ liệu
    IF EXISTS (
        SELECT 1
        FROM dbo.AIAnalysisVersion
    )
        THROW 51000, 'AIAnalysisVersion is not empty. Migration stopped.', 1;

    -- 3. Ngăn chạy migration lần thứ hai
    IF COL_LENGTH('dbo.AIAnalysisVersion', 'content') IS NOT NULL
       OR COL_LENGTH('dbo.AIAnalysisVersion', 'input_snapshot') IS NOT NULL
        THROW 51000, 'Migration appears to have been applied already.', 1;

    -- 4. Xóa Foreign Key đến bảng users
    IF OBJECT_ID('dbo.FK_AIAnalysisVersion_CreatedBy', 'F') IS NOT NULL
BEGIN
ALTER TABLE dbo.AIAnalysisVersion
DROP CONSTRAINT FK_AIAnalysisVersion_CreatedBy;
END;

    -- 5. Xóa các index cũ để tạo lại theo thiết kế
DROP INDEX IF EXISTS UX_AIAnalysisVersion_Current
        ON dbo.AIAnalysisVersion;

DROP INDEX IF EXISTS IX_AIAnalysisVersion_Match_CreatedAt
        ON dbo.AIAnalysisVersion;

-- 6. Xóa các default constraint trên cột sắp xóa
--    và default cũ của is_current
DECLARE @sql NVARCHAR(MAX) = N'';

SELECT @sql +=
        N'ALTER TABLE dbo.AIAnalysisVersion DROP CONSTRAINT '
        + QUOTENAME(dc.name) + N';'
FROM sys.default_constraints dc
    INNER JOIN sys.columns c
ON c.object_id = dc.parent_object_id
    AND c.column_id = dc.parent_column_id
WHERE dc.parent_object_id =
    OBJECT_ID('dbo.AIAnalysisVersion')
  AND c.name IN (
    'ai_model',
    'prompt_version',
    'summary',
    'key_moments',
    'tactical_analysis',
    'is_current'
    );

IF @sql <> N''
        EXEC sp_executesql @sql;

    -- 7. Xóa các cột không thuộc Data Dictionary đã duyệt
ALTER TABLE dbo.AIAnalysisVersion
DROP COLUMN
        ai_model,
        prompt_version,
        summary,
        key_moments,
        tactical_analysis,
        created_by_user_id;

    -- 8. Thêm hai cột theo thiết kế A
ALTER TABLE dbo.AIAnalysisVersion
    ADD
        content NVARCHAR(MAX) NOT NULL,
        input_snapshot NVARCHAR(MAX) NOT NULL;

-- 9. Khôi phục default constraint cho is_current
ALTER TABLE dbo.AIAnalysisVersion
    ADD CONSTRAINT DF_AIAnalysisVersion_is_current
        DEFAULT 0 FOR is_current;

-- 10. Thêm CHECK constraint kiểm tra JSON
--     Dùng sp_executesql để biên dịch sau khi cột đã tồn tại
EXEC sp_executesql N'
        ALTER TABLE dbo.AIAnalysisVersion
        ADD CONSTRAINT CK_AIAnalysisVersion_Content_JSON
            CHECK (ISJSON(content) = 1);
    ';

EXEC sp_executesql N'
        ALTER TABLE dbo.AIAnalysisVersion
        ADD CONSTRAINT CK_AIAnalysisVersion_Snapshot_JSON
            CHECK (ISJSON(input_snapshot) = 1);
    ';

    -- 11. Mỗi trận chỉ có một bản phân tích hiện tại
CREATE UNIQUE INDEX UX_AIAnalysisVersion_Current
    ON dbo.AIAnalysisVersion(match_id)
    WHERE is_current = 1;

-- 12. Index phục vụ truy vấn lịch sử phân tích
CREATE INDEX IX_AIAnalysisVersion_Match_CreatedAt
    ON dbo.AIAnalysisVersion(match_id, created_at DESC);

COMMIT TRANSACTION;

PRINT 'AIAnalysisVersion migration completed successfully.';

END TRY
BEGIN CATCH

IF @@TRANCOUNT > 0
        ROLLBACK TRANSACTION;

    THROW;

END CATCH;
GO

SELECT
    COLUMN_NAME,
    DATA_TYPE,
    IS_NULLABLE
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_NAME = 'AIAnalysisVersion'
ORDER BY ORDINAL_POSITION;

SELECT
    name,
    type_desc
FROM sys.objects
WHERE parent_object_id = OBJECT_ID('dbo.AIAnalysisVersion')
  AND type = 'C';

SELECT
    name,
    is_unique,
    has_filter,
    filter_definition
FROM sys.indexes
WHERE object_id = OBJECT_ID('dbo.AIAnalysisVersion')
  AND name IN (
               'UX_AIAnalysisVersion_Current',
               'IX_AIAnalysisVersion_Match_CreatedAt'
    );
