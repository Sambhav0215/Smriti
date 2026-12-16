-- Expected values (energy tables) - app ki asli "current based" query ke logic ke hisaab se.
-- Current  : b2_date aur d3_date dono cycle mahine ke andar
-- H1 (pichla mahina): d3_date cycle mahine ke andar, b2_date pichle mahine ke andar
-- TOD (b4): pehle b4 ki apni current row; wo na mile tabhi b4 ki H1 row (b3 se koi link nahi)
-- EXISTS_IN_MASTER = Y tabhi jab meter usi mahine ki CONSUMER_MASTER me bhi ho aur PostgreSQL file_upload_trans me bhi; warna N.
-- Consumer master (usi mahine ki CONSUMER_MASTER_MMYYYY): HAS_SOLAR (SOLOR_TAG=Y entry), HAS_NONSOLAR.
-- SOLOR_TAG = Y wali row me TOD NULL hone ka rule Java me har CSV row par lagta hai (kyunki ek meter ki master me 2 entry ho sakti hain).
WITH
fut AS (
    SELECT DISTINCT F.METER_ID AS meter_id
    FROM postgresql('{{PGHOST}}', '{{PGDB}}', 'file_upload_trans_{{YYYYMM}}', '{{PGUSER}}', '{{PGPASS}}', 'dbo') AS F
    WHERE F."MONTH" = '{{MM}}' AND F."YEAR" = '{{YYYY}}' AND length(F.METER_ID) > 1
      AND F.METER_ID IN ({{METERS}})
),
b3c AS (
    SELECT meter_id, meter_time AS c_time, kvah AS c_kvah, kwh AS c_kwh, kvah_e AS c_kvah_e, kwh_e AS c_kwh_e
    FROM {{DB}}.energy_b3_trans
    WHERE toDate(b2_date) BETWEEN toDate('{{FROM}}') AND toDate('{{TO}}')
      AND toDate(d3_date) BETWEEN toDate('{{FROM}}') AND toDate('{{TO}}')
      AND meter_id IN ({{METERS}})
    ORDER BY d3_date DESC, b2_date DESC
    LIMIT 1 BY meter_id
),
b3h AS (
    SELECT meter_id, meter_time AS h_time, kvah AS h_kvah, kwh AS h_kwh, kvah_e AS h_kvah_e, kwh_e AS h_kwh_e
    FROM {{DB}}.energy_b3_trans
    WHERE toDate(d3_date) BETWEEN toDate('{{FROM}}') AND toDate('{{TO}}')
      AND toDate(b2_date) BETWEEN addMonths(toDate('{{FROM}}'), -1) AND toLastDayOfMonth(addMonths(toDate('{{FROM}}'), -1))
      AND meter_id IN ({{METERS}})
    ORDER BY d3_date DESC, b2_date DESC
    LIMIT 1 BY meter_id
),
b5c AS (
    SELECT meter_id, kva AS c_kva, kw AS c_kw
    FROM {{DB}}.energy_b5_trans
    WHERE toDate(b2_date) BETWEEN toDate('{{FROM}}') AND toDate('{{TO}}')
      AND toDate(d3_date) BETWEEN toDate('{{FROM}}') AND toDate('{{TO}}')
      AND meter_id IN ({{METERS}})
    ORDER BY d3_date DESC, b2_date DESC
    LIMIT 1 BY meter_id
),
b5h AS (
    SELECT meter_id, kva AS h_kva, kw AS h_kw
    FROM {{DB}}.energy_b5_trans
    WHERE toDate(d3_date) BETWEEN toDate('{{FROM}}') AND toDate('{{TO}}')
      AND toDate(b2_date) BETWEEN addMonths(toDate('{{FROM}}'), -1) AND toLastDayOfMonth(addMonths(toDate('{{FROM}}'), -1))
      AND meter_id IN ({{METERS}})
    ORDER BY d3_date DESC, b2_date DESC
    LIMIT 1 BY meter_id
),
b4c AS (
    SELECT meter_id, meter_time AS t_time, kvah_tod1, kvah_tod2, kvah_tod3, kvah_tod4, kvah_tod5, kvah_tod6, kvah_tod7, kvah_tod8, kwh_tod1, kwh_tod2, kwh_tod3, kwh_tod4, kwh_tod5, kwh_tod6, kwh_tod7, kwh_tod8
    FROM {{DB}}.energy_b4_trans
    WHERE toDate(b2_date) BETWEEN toDate('{{FROM}}') AND toDate('{{TO}}')
      AND toDate(d3_date) BETWEEN toDate('{{FROM}}') AND toDate('{{TO}}')
      AND meter_id IN ({{METERS}})
    ORDER BY d3_date DESC, b2_date DESC
    LIMIT 1 BY meter_id
),
b4h AS (
    SELECT meter_id, meter_time AS ht_time, kvah_tod1 AS h_kvah_tod1, kvah_tod2 AS h_kvah_tod2, kvah_tod3 AS h_kvah_tod3, kvah_tod4 AS h_kvah_tod4, kvah_tod5 AS h_kvah_tod5, kvah_tod6 AS h_kvah_tod6, kvah_tod7 AS h_kvah_tod7, kvah_tod8 AS h_kvah_tod8, kwh_tod1 AS h_kwh_tod1, kwh_tod2 AS h_kwh_tod2, kwh_tod3 AS h_kwh_tod3, kwh_tod4 AS h_kwh_tod4, kwh_tod5 AS h_kwh_tod5, kwh_tod6 AS h_kwh_tod6, kwh_tod7 AS h_kwh_tod7, kwh_tod8 AS h_kwh_tod8
    FROM {{DB}}.energy_b4_trans
    WHERE toDate(d3_date) BETWEEN toDate('{{FROM}}') AND toDate('{{TO}}')
      AND toDate(b2_date) BETWEEN addMonths(toDate('{{FROM}}'), -1) AND toLastDayOfMonth(addMonths(toDate('{{FROM}}'), -1))
      AND meter_id IN ({{METERS}})
    ORDER BY d3_date DESC, b2_date DESC
    LIMIT 1 BY meter_id
),
cm AS (
    SELECT meter_id, max(is_solar) AS max_solar, min(is_solar) AS min_solar
    FROM (
        SELECT METER_ID AS meter_id,
               if(upper(trim(toString(ifNull(SOLOR_TAG, '')))) IN ('Y', 'YES'), 1, 0) AS is_solar
        FROM {{MDB}}.CONSUMER_MASTER_{{MMYYYY}}
        WHERE lower(CONSUMER_STATUS) IN ('b', 'in service') AND length(METER_ID) > 1
          AND METER_ID IN ({{METERS}})
        UNION ALL
        SELECT METER_ID2 AS meter_id,
               if(upper(trim(toString(ifNull(SOLOR_TAG, '')))) IN ('Y', 'YES'), 1, 0) AS is_solar
        FROM {{MDB}}.CONSUMER_MASTER_{{MMYYYY}}
        WHERE lower(CONSUMER_STATUS) IN ('b', 'in service') AND length(METER_ID2) > 1
          AND METER_ID2 IN ({{METERS}})
    )
    GROUP BY meter_id
)
SELECT
    m.meter_id AS METER_ID,
    if(cm.meter_id IS NOT NULL AND fut.meter_id IS NOT NULL, 'Y', 'N') AS EXISTS_IN_MASTER,
    ifNull(cm.max_solar, 0) AS HAS_SOLAR,
    if(cm.min_solar IS NULL, 0, 1 - cm.min_solar) AS HAS_NONSOLAR,
    b3c.c_time AS RDATE,
    if(b4c.t_time IS NOT NULL, b4c.kvah_tod1, b4h.h_kvah_tod1) AS CURR_TOD1_KVAH,
    if(b4c.t_time IS NOT NULL, b4c.kvah_tod2, b4h.h_kvah_tod2) AS CURR_TOD2_KVAH,
    if(b4c.t_time IS NOT NULL, b4c.kvah_tod3, b4h.h_kvah_tod3) AS CURR_TOD3_KVAH,
    if(b4c.t_time IS NOT NULL, b4c.kvah_tod4, b4h.h_kvah_tod4) AS CURR_TOD4_KVAH,
    if(b4c.t_time IS NOT NULL, b4c.kvah_tod5, b4h.h_kvah_tod5) AS CURR_TOD5_KVAH,
    if(b4c.t_time IS NOT NULL, b4c.kvah_tod6, b4h.h_kvah_tod6) AS CURR_TOD6_KVAH,
    if(b4c.t_time IS NOT NULL, b4c.kvah_tod7, b4h.h_kvah_tod7) AS CURR_TOD7_KVAH,
    if(b4c.t_time IS NOT NULL, b4c.kvah_tod8, b4h.h_kvah_tod8) AS CURR_TOD8_KVAH,
    if(b4c.t_time IS NOT NULL, b4c.kwh_tod1, b4h.h_kwh_tod1) AS CURR_TOD1_KWH,
    if(b4c.t_time IS NOT NULL, b4c.kwh_tod2, b4h.h_kwh_tod2) AS CURR_TOD2_KWH,
    if(b4c.t_time IS NOT NULL, b4c.kwh_tod3, b4h.h_kwh_tod3) AS CURR_TOD3_KWH,
    if(b4c.t_time IS NOT NULL, b4c.kwh_tod4, b4h.h_kwh_tod4) AS CURR_TOD4_KWH,
    if(b4c.t_time IS NOT NULL, b4c.kwh_tod5, b4h.h_kwh_tod5) AS CURR_TOD5_KWH,
    if(b4c.t_time IS NOT NULL, b4c.kwh_tod6, b4h.h_kwh_tod6) AS CURR_TOD6_KWH,
    if(b4c.t_time IS NOT NULL, b4c.kwh_tod7, b4h.h_kwh_tod7) AS CURR_TOD7_KWH,
    if(b4c.t_time IS NOT NULL, b4c.kwh_tod8, b4h.h_kwh_tod8) AS CURR_TOD8_KWH,
    if(b3c.c_kvah IS NULL AND b3c.c_kwh IS NULL, b3h.h_kvah, b3c.c_kvah) AS KVAH_I,
    if(b3c.c_kvah_e IS NULL AND b3c.c_kwh_e IS NULL, b3h.h_kvah_e, b3c.c_kvah_e) AS KVAH_E,
    if(b3c.c_kvah IS NULL AND b3c.c_kwh IS NULL, b3h.h_kwh, b3c.c_kwh) AS KWH_I,
    if(b3c.c_kvah_e IS NULL AND b3c.c_kwh_e IS NULL, b3h.h_kwh_e, b3c.c_kwh_e) AS KWH_E,
    if(b5h.h_kva IS NULL, b5c.c_kva, b5h.h_kva) AS KVA,
    if(b5h.h_kw IS NULL, b5c.c_kw, b5h.h_kw) AS KW
FROM (SELECT arrayJoin([{{METERS}}]) AS meter_id) AS m
LEFT JOIN b3c ON b3c.meter_id = m.meter_id
LEFT JOIN b3h ON b3h.meter_id = m.meter_id
LEFT JOIN b5c ON b5c.meter_id = m.meter_id
LEFT JOIN b5h ON b5h.meter_id = m.meter_id
LEFT JOIN b4c ON b4c.meter_id = m.meter_id
LEFT JOIN b4h ON b4h.meter_id = m.meter_id
LEFT JOIN cm ON cm.meter_id = m.meter_id
LEFT JOIN fut ON fut.meter_id = m.meter_id
SETTINGS join_use_nulls = 1