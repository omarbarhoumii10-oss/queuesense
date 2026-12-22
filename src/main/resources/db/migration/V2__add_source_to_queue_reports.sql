-- V2: tell real reports apart from generated (simulated) ones.
-- Existing rows are real user reports.

ALTER TABLE queue_reports ADD COLUMN source VARCHAR(16) DEFAULT 'USER' NOT NULL;
