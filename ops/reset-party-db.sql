-- Execute against the Wish Map database with its API stopped.
-- The next API startup rebuilds application tables using B49 and V50.
BEGIN;
SET LOCAL lock_timeout = '5s';
SET LOCAL statement_timeout = '30s';

-- Drop application tables together so their foreign keys are removed atomically.
-- Explicit public names keep Supabase-managed schemas outside this operation.
DROP TABLE IF EXISTS
    public.party_members,
    public.parties,
    public.phone_verifications,
    public.sms_daily_quota,
    public.notifications,
    public.reports,
    public.blocked_users,
    public.user_agreements,
    public.app_version_control,
    public.lunch_vote_selections,
    public.lunch_vote_candidates,
    public.lunch_votes,
    public.group_members,
    public.groups,
    public.friends,
    public.comment_images,
    public.comment_tags,
    public.comments,
    public.visits,
    public.likes,
    public.like_groups,
    public.bookmarks,
    public.categories,
    public.place_category_tags,
    public.naver_category_mapping,
    public.place_categories,
    public.trend_tags,
    public._backup_places_v42,
    public.restaurant_images,
    public.restaurants,
    public.places,
    public.social_accounts,
    public.users,
    public.flyway_schema_history;

COMMIT;
