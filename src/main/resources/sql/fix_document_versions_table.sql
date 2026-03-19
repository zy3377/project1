-- 修复 document_versions 表结构，添加缺失的字段

-- 检查并添加 original_filename 字段
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 
        FROM information_schema.columns 
        WHERE table_name = 'document_versions' 
        AND column_name = 'original_filename'
    ) THEN
        ALTER TABLE document_versions ADD COLUMN original_filename VARCHAR(500);
    END IF;
END $$;

-- 检查并添加 version_number 字段（如果还没有）
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 
        FROM information_schema.columns 
        WHERE table_name = 'document_versions' 
        AND column_name = 'version_number'
    ) THEN
        ALTER TABLE document_versions ADD COLUMN version_number INTEGER;
    END IF;
END $$;

-- 如果有旧的 version 字段，需要迁移数据到 version_number
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 
        FROM information_schema.columns 
        WHERE table_name = 'document_versions' 
        AND column_name = 'version'
    ) THEN
        -- 将 version 的数据复制到 version_number
        UPDATE document_versions SET version_number = version WHERE version_number IS NULL;
        
        -- 删除旧的 version 字段
        ALTER TABLE document_versions DROP COLUMN version;
    END IF;
END $$;

-- 确保所有必要的字段都存在
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 
        FROM information_schema.columns 
        WHERE table_name = 'document_versions' 
        AND column_name = 'file_type'
    ) THEN
        ALTER TABLE document_versions ADD COLUMN file_type VARCHAR(100);
    END IF;
    
    IF NOT EXISTS (
        SELECT 1 
        FROM information_schema.columns 
        WHERE table_name = 'document_versions' 
        AND column_name = 'size_bytes'
    ) THEN
        ALTER TABLE document_versions ADD COLUMN size_bytes BIGINT;
    END IF;
    
    IF NOT EXISTS (
        SELECT 1 
        FROM information_schema.columns 
        WHERE table_name = 'document_versions' 
        AND column_name = 'object_key'
    ) THEN
        ALTER TABLE document_versions ADD COLUMN object_key VARCHAR(500);
    END IF;
    
    IF NOT EXISTS (
        SELECT 1 
        FROM information_schema.columns 
        WHERE table_name = 'document_versions' 
        AND column_name = 'status'
    ) THEN
        ALTER TABLE document_versions ADD COLUMN status VARCHAR(50) DEFAULT 'processing';
    END IF;
END $$;

-- 更新唯一约束
DO $$
BEGIN
    -- 删除旧的唯一约束（如果存在）
    IF EXISTS (
        SELECT 1 
        FROM pg_constraint 
        WHERE conname = 'document_versions_document_id_version_key'
    ) THEN
        ALTER TABLE document_versions DROP CONSTRAINT document_versions_document_id_version_key;
    END IF;
    
    -- 添加新的唯一约束
    IF NOT EXISTS (
        SELECT 1 
        FROM pg_constraint 
        WHERE conname = 'document_versions_document_id_version_number_key'
    ) THEN
        ALTER TABLE document_versions ADD CONSTRAINT document_versions_document_id_version_number_key UNIQUE(document_id, version_number);
    END IF;
END $$;

-- 显示表结构确认
SELECT column_name, data_type, character_maximum_length 
FROM information_schema.columns 
WHERE table_name = 'document_versions' 
ORDER BY ordinal_position;