-- History based download: sirf H1 row. d3_date cycle mahine me aur b2_date pichle mahine me ho to value, warna koi value nahi (NULL/khaali).
-- Current row ya current se fallback is report me nahi hai. Baaki logic current wale jaisa hi.
-- EXISTS_IN_MASTER = Y tabhi jab meter usi mahine ki CONSUMER_MASTER me bhi ho aur PostgreSQL file_upload_trans me bhi; warna N.
-- Solar rule: solar tag wali row me TOD khaali hone chahiye (validator har CSV row par lagata hai).
WITH
fut AS (
    SELECT DISTINCT F.METER_ID AS meter_id
    FROM postgresql('{{PGHOST}}', '{{PGDB}}', 'file_upload_trans_{{YYYYMM}}', '{{PGUSER}}', '{{PGPASS}}', 'dbo') AS F
    WHERE F."MONTH" = '{{MM}}' AND F."YEAR" = '{{YYYY}}' AND length(F.METER_ID) > 1
      AND F.METER_ID IN ({{METERS}})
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
b5h AS (
    SELECT meter_id, kva AS h_kva, kw AS h_kw
    FROM {{DB}}.energy_b5_trans
    WHERE toDate(d3_date) BETWEEN toDate('{{FROM}}') AND toDate('{{TO}}')
      AND toDate(b2_date) BETWEEN addMonths(toDate('{{FROM}}'), -1) AND toLastDayOfMonth(addMonths(toDate('{{FROM}}'), -1))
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
    b3h.h_time AS RDATE,
    b4h.h_kvah_tod1 AS CURR_TOD1_KVAH,
    b4h.h_kvah_tod2 AS CURR_TOD2_KVAH,
    b4h.h_kvah_tod3 AS CURR_TOD3_KVAH,
    b4h.h_kvah_tod4 AS CURR_TOD4_KVAH,
    b4h.h_kvah_tod5 AS CURR_TOD5_KVAH,
    b4h.h_kvah_tod6 AS CURR_TOD6_KVAH,
    b4h.h_kvah_tod7 AS CURR_TOD7_KVAH,
    b4h.h_kvah_tod8 AS CURR_TOD8_KVAH,
    b4h.h_kwh_tod1 AS CURR_TOD1_KWH,
    b4h.h_kwh_tod2 AS CURR_TOD2_KWH,
    b4h.h_kwh_tod3 AS CURR_TOD3_KWH,
    b4h.h_kwh_tod4 AS CURR_TOD4_KWH,
    b4h.h_kwh_tod5 AS CURR_TOD5_KWH,
    b4h.h_kwh_tod6 AS CURR_TOD6_KWH,
    b4h.h_kwh_tod7 AS CURR_TOD7_KWH,
    b4h.h_kwh_tod8 AS CURR_TOD8_KWH,
    b3h.h_kvah AS KVAH_I,
    b3h.h_kvah_e AS KVAH_E,
    b3h.h_kwh AS KWH_I,
    b3h.h_kwh_e AS KWH_E,
    b5h.h_kva AS KVA,
    b5h.h_kw AS KW
FROM (SELECT arrayJoin([{{METERS}}]) AS meter_id) AS m
LEFT JOIN b3h ON b3h.meter_id = m.meter_id
LEFT JOIN b5h ON b5h.meter_id = m.meter_id
LEFT JOIN b4h ON b4h.meter_id = m.meter_id
LEFT JOIN cm ON cm.meter_id = m.meter_id
LEFT JOIN fut ON fut.meter_id = m.meter_id
SETTINGS join_use_nulls = 1
