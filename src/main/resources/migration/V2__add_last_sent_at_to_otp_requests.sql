-- Migration: Add last_sent_at column to otp_requests table
-- Run this SQL manually on your PostgreSQL database

ALTER TABLE otp_requests 
ADD COLUMN IF NOT EXISTS last_sent_at TIMESTAMP WITH TIME ZONE;

-- Update existing records: set last_sent_at = created_at for records that don't have it
UPDATE otp_requests 
SET last_sent_at = created_at 
WHERE last_sent_at IS NULL;

-- Optional: Add comment
COMMENT ON COLUMN otp_requests.last_sent_at IS 'Timestamp of last OTP send (for cooldown check)';
