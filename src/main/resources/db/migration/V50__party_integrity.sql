-- Applied both after the fresh party baseline and when upgrading a V49 database.
ALTER TABLE users
    ADD CONSTRAINT users_phone_format CHECK (phone IS NULL OR phone ~ '^010[0-9]{8}$'),
    ADD CONSTRAINT users_role_valid CHECK (role IN ('USER', 'ADMIN'));

ALTER TABLE phone_verifications
    ADD CONSTRAINT phone_verifications_phone_format CHECK (phone ~ '^010[0-9]{8}$'),
    ADD CONSTRAINT phone_verifications_attempts_valid CHECK (attempts BETWEEN 0 AND 5),
    ADD CONSTRAINT phone_verifications_sent_count_valid CHECK (sent_count BETWEEN 0 AND 5),
    ADD CONSTRAINT phone_verifications_code_pair CHECK (
        (code_hash IS NULL AND expires_at IS NULL) OR
        (code_hash ~ '^[0-9a-f]{64}$' AND expires_at IS NOT NULL AND code_hash IS NOT NULL)
    );

ALTER TABLE sms_daily_quota
    ADD CONSTRAINT sms_daily_quota_nonnegative CHECK (sent_count >= 0);

ALTER TABLE parties
    ADD CONSTRAINT parties_title_valid CHECK (char_length(btrim(title)) BETWEEN 2 AND 80),
    ADD CONSTRAINT parties_venue_name_valid CHECK (char_length(btrim(venue_name)) BETWEEN 2 AND 120),
    ADD CONSTRAINT parties_venue_address_valid CHECK (char_length(btrim(venue_address)) BETWEEN 2 AND 255),
    ADD CONSTRAINT parties_category_valid CHECK (category ~ '^[A-Z_]{2,30}$'),
    ADD CONSTRAINT parties_latitude_valid CHECK (latitude BETWEEN -90 AND 90),
    ADD CONSTRAINT parties_longitude_valid CHECK (longitude BETWEEN -180 AND 180),
    ADD CONSTRAINT parties_status_valid CHECK (status IN ('OPEN', 'CANCELLED'));
CREATE INDEX idx_parties_host ON parties(host_id);

ALTER TABLE party_members
    ADD CONSTRAINT party_members_status_valid CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'WITHDRAWN'));
CREATE INDEX idx_party_members_party_status ON party_members(party_id, status);

-- All user-owned records are removed consistently when an account is deleted.
ALTER TABLE reports
    DROP CONSTRAINT reports_reporter_id_fkey,
    ADD CONSTRAINT reports_reporter_id_fkey FOREIGN KEY (reporter_id) REFERENCES users(id) ON DELETE CASCADE,
    ADD CONSTRAINT reports_target_type_valid CHECK (target_type IN ('PARTY', 'USER')),
    ADD CONSTRAINT reports_reason_valid CHECK (reason IN ('SPAM', 'INAPPROPRIATE', 'FALSE_INFO', 'OTHER')),
    ADD CONSTRAINT reports_status_valid CHECK (status IN ('PENDING', 'RESOLVED', 'DISMISSED'));
CREATE INDEX idx_reports_target ON reports(target_type, target_id, status);

ALTER TABLE blocked_users
    DROP CONSTRAINT blocked_users_blocker_id_fkey,
    DROP CONSTRAINT blocked_users_blocked_id_fkey,
    ADD CONSTRAINT blocked_users_blocker_id_fkey FOREIGN KEY (blocker_id) REFERENCES users(id) ON DELETE CASCADE,
    ADD CONSTRAINT blocked_users_blocked_id_fkey FOREIGN KEY (blocked_id) REFERENCES users(id) ON DELETE CASCADE,
    ADD CONSTRAINT blocked_users_different_users CHECK (blocker_id <> blocked_id);
CREATE INDEX idx_blocked_users_blocked ON blocked_users(blocked_id);

ALTER TABLE user_agreements
    DROP CONSTRAINT user_agreements_user_id_fkey,
    ADD CONSTRAINT user_agreements_user_id_fkey FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    ADD CONSTRAINT user_agreements_type_valid CHECK (agreement_type IN ('TERMS_OF_SERVICE'));
