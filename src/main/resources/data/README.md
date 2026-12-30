# Bangladesh location seed data

`bangladesh-locations.tsv` is a data resource, not application logic. Its English location names and hierarchy were built from the public CSV files in [palashmondal/bdgeocode](https://github.com/palashmondal/bdgeocode), whose README attributes names and spelling to the Government of Bangladesh National Portal: <https://bangladesh.gov.bd/views/union-list>.

The source snapshot contains 8 divisions, 64 districts, 499 upazilas and 4,567 unions. It does not include city-corporation wards or locality names. Admins can add those as `UNION_WARD` and `AREA_LOCALITY` records or import them from a reviewed CSV. Service coverage remains a separate setting and is not enabled by importing a location.

Automatic seeders are disabled by default, including in the local profile. To seed a local MongoDB intentionally, set `LOCATION_SEED_ENABLED=true`; location records are inserted in small non-transactional batches so a transient Atlas transaction conflict cannot abort startup. Set `DEMO_SEED_ENABLED=true` separately to add the application demo records. Check `MONGODB_URI` before enabling either option.

Upstream data: https://github.com/palashmondal/bdgeocode (data belongs to the Government of Bangladesh; upstream code is MIT-licensed).
