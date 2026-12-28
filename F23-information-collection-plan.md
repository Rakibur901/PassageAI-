# F23 Automated Information Collection — build plan

Branch: `feature/F23-information-collection`. Migration `V17`.

## Change to the original plan

The class diagram had `ReferenceSource` but nowhere to keep an update that waits
for review. `V17` adds `collected_updates` next to `reference_sources`.

Sources are **JSON feeds, not web pages**. A feed is a list of records with the
same field names as the admin forms, for example
`docs/sample-feeds/universities.json`. Reading facts out of arbitrary HTML pages
would need a separate parser per site and would break whenever a site changes.

## Endpoints (`DataSourceController`, ADMIN only)

- `GET, POST /api/admin/sources`; `PUT, DELETE /api/admin/sources/{id}`
- `POST /api/admin/sources/{id}/collect` → counts, or 502 when the source fails
- `GET /api/admin/collected-updates` → pending updates with field-by-field changes
- `PATCH /api/admin/collected-updates/{id}` `{ "approved": true }` → 204, 409 if
  already reviewed

## Rules

- A record is matched to live data by its natural key, ignoring case: name and
  country (university), name and provider (scholarship), title and country
  (occupation), name and city (hospital), country and visa type (visa requirement).
- Only new or different records are queued. Collecting again refreshes the
  waiting update. A rejected record returns only when its content changes.
- Approving goes through `AdminReferenceService`, so it follows the same
  validation as the admin forms. Fields the source did not send stay as they are.
- A daily job collects every source whose interval has passed. Paused sources are
  skipped; failed ones are retried. One failure does not stop the others.

## Safety

The server requests a URL an admin typed. `SourceFetcher` therefore allows only
http(s), refuses private and loopback addresses, does not follow redirects, and
limits a response to 2 MB, 200 records and 30 seconds. A hostile DNS server could
still change its answer between the check and the request; only admins can add
sources, so that risk is accepted.

## Demo on your own machine

1. Set `COLLECTION_ALLOW_PRIVATE_HOSTS=true` in `controller/.env`.
2. `python3 -m http.server 9000 -d docs/sample-feeds`
3. In Data sources, add `http://localhost:9000/universities.json` and collect it.

## Done when

- [x] `DataCollectionServiceTest` and `SourceFetcherTest` pass
- [x] every data type collected, approved and collected again on the running app
- [x] full backend suite and frontend build pass
