
ALTER TABLE public.vehicles
    ADD COLUMN archived_at TIMESTAMPTZ NULL;

CREATE INDEX idx_vehicles_archived_at
    ON public.vehicles (archived_at)
    WHERE archived_at IS NOT NULL;
