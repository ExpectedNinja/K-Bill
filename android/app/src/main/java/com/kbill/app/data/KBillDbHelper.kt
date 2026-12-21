package com.kbill.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class KBillDbHelper(context: Context) : SQLiteOpenHelper(context, "kbill.db", null, 5) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS product (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                server_pid INTEGER,
                record_uuid TEXT,
                dirty_yn INTEGER NOT NULL DEFAULT 1,
                product_name TEXT NOT NULL,
                hsn_code TEXT,
                product_desc TEXT,
                create_timestamp TEXT,
                upd_timestamp TEXT,
                addition_source INTEGER,
                delivery_charge_in_cur REAL,
                status_date TEXT,
                active_yn INTEGER NOT NULL DEFAULT 1,
                gst REAL,
                child_ids TEXT,
                genre TEXT,
                hd_sd TEXT,
                pay_fta TEXT,
                is_bouquet INTEGER,
                channel_price REAL,
                broadcaster TEXT,
                product_code TEXT,
                is_holiday INTEGER NOT NULL DEFAULT 0,
                UNIQUE (product_name) ON CONFLICT IGNORE
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS product_rate (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                record_uuid TEXT,
                dirty_yn INTEGER NOT NULL DEFAULT 1,
                product_id INTEGER,
                frequency_id INTEGER,
                product_bill_type_id INTEGER,
                rate_amount REAL,
                start_date TEXT NOT NULL,
                end_date TEXT,
                addition_source INTEGER,
                create_timestamp TEXT,
                upd_timestamp TEXT,
                FOREIGN KEY (product_id) REFERENCES product (_id)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS customer (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                server_cid INTEGER,
                external_id TEXT,
                record_uuid TEXT,
                dirty_yn INTEGER NOT NULL DEFAULT 1,
                full_name TEXT NOT NULL,
                remark TEXT,
                follow_up_date TEXT,
                follow_up_comments TEXT,
                bill_name TEXT NOT NULL,
                locality TEXT,
                seq_no REAL,
                email TEXT,
                mobile1 TEXT,
                mobile2 TEXT,
                billing_address TEXT,
                delivery_address TEXT,
                last_bill_date TEXT,
                last_bill_amount REAL,
                last_payment_timestamp TEXT,
                last_payment_amount REAL,
                last_payment_mode TEXT,
                balance_amount REAL,
                unbilled_amount REAL,
                unbilled_date TEXT,
                addition_source INTEGER,
                create_timestamp TEXT,
                upd_timestamp TEXT,
                bill_type INTEGER,
                bill_frequency INTEGER,
                generate_bill INTEGER,
                is_paid_online INTEGER,
                customer_delivery_charge_in_cur REAL,
                active_yn INTEGER NOT NULL DEFAULT 1,
                status_date TEXT,
                gst_no TEXT,
                igst_applicable INTEGER,
                security_deposit REAL NOT NULL DEFAULT 0,
                due_date TEXT,
                customer_code TEXT,
                latitude REAL,
                longitude REAL,
                is_deleted INTEGER NOT NULL DEFAULT 0,
                deleted_at TEXT,
                UNIQUE (full_name) ON CONFLICT IGNORE
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS subscription (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                record_uuid TEXT,
                dirty_yn INTEGER NOT NULL DEFAULT 1,
                customer_id INTEGER,
                product_id INTEGER,
                qty REAL,
                custom_rate REAL,
                active_yn INTEGER NOT NULL DEFAULT 1,
                start_date TEXT NOT NULL,
                end_date TEXT,
                addition_source INTEGER,
                create_timestamp TEXT,
                upd_timestamp TEXT,
                FOREIGN KEY (product_id) REFERENCES product (_id),
                FOREIGN KEY (customer_id) REFERENCES customer (_id)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS payment (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                record_uuid TEXT,
                dirty_yn INTEGER NOT NULL DEFAULT 1,
                customer_id INTEGER,
                paid_amount REAL,
                discount REAL,
                payment_amount REAL,
                mode INTEGER,
                addition_source INTEGER,
                record_timestamp TEXT,
                create_timestamp TEXT,
                upd_timestamp TEXT,
                source_name TEXT,
                comment TEXT,
                image_url TEXT,
                signature BLOB,
                FOREIGN KEY (customer_id) REFERENCES customer (_id)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS payment_backup (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                record_uuid TEXT,
                dirty_yn INTEGER NOT NULL DEFAULT 1,
                customer_id INTEGER,
                paid_amount REAL,
                discount REAL,
                payment_amount REAL,
                mode INTEGER,
                addition_source INTEGER,
                record_timestamp TEXT,
                create_timestamp TEXT,
                upd_timestamp TEXT,
                source_name TEXT,
                comment TEXT,
                image_url TEXT,
                signature BLOB,
                FOREIGN KEY (customer_id) REFERENCES customer (_id)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS shop_balance (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                record_uuid TEXT,
                dirty_yn INTEGER NOT NULL DEFAULT 1,
                customer_id INTEGER,
                payment_amount REAL,
                type INTEGER,
                record_timestamp TEXT,
                create_timestamp TEXT,
                upd_timestamp TEXT,
                comment TEXT,
                image BLOB,
                date TEXT,
                FOREIGN KEY (customer_id) REFERENCES customer (_id)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS sync_log (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                table_name TEXT,
                local_version INTEGER,
                server_version INTEGER,
                last_sync_timestamp TEXT,
                last_sync_status INTEGER,
                create_timestamp TEXT,
                upd_timestamp TEXT
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS hardware_detail (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                server_id INTEGER,
                record_uuid TEXT,
                dirty_yn INTEGER NOT NULL DEFAULT 1,
                c_id INTEGER,
                c_server_id TEXT,
                stb_name TEXT,
                membership_no TEXT,
                stb_no TEXT,
                card_no TEXT,
                mac_address TEXT,
                active_yn INTEGER NOT NULL DEFAULT 1,
                addition_source INTEGER,
                create_timestamp TEXT,
                upd_timestamp TEXT,
                UNIQUE (server_id) ON CONFLICT IGNORE
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS app_settings (
                key TEXT PRIMARY KEY,
                value TEXT
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS expense (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                record_uuid TEXT,
                dirty_yn INTEGER NOT NULL DEFAULT 1,
                title TEXT NOT NULL,
                category TEXT NOT NULL DEFAULT 'General',
                amount REAL NOT NULL DEFAULT 0,
                date TEXT NOT NULL,
                note TEXT,
                create_timestamp TEXT,
                upd_timestamp TEXT
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS complaint (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                record_uuid TEXT,
                dirty_yn INTEGER NOT NULL DEFAULT 1,
                customer_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                description TEXT,
                status TEXT NOT NULL DEFAULT 'Open',
                created_at TEXT NOT NULL,
                upd_timestamp TEXT,
                FOREIGN KEY (customer_id) REFERENCES customer (_id)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS agent (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                record_uuid TEXT,
                dirty_yn INTEGER NOT NULL DEFAULT 1,
                name TEXT NOT NULL,
                phone TEXT,
                pin TEXT,
                active_yn INTEGER NOT NULL DEFAULT 1,
                permissions_json TEXT NOT NULL,
                create_timestamp TEXT,
                upd_timestamp TEXT
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            val tables = listOf(
                "product", "product_rate", "customer", "subscription",
                "payment", "payment_backup", "shop_balance", "hardware_detail"
            )
            for (t in tables) {
                try { db.execSQL("ALTER TABLE $t ADD COLUMN record_uuid TEXT") } catch (_: Exception) {}
                try { db.execSQL("ALTER TABLE $t ADD COLUMN dirty_yn INTEGER NOT NULL DEFAULT 1") } catch (_: Exception) {}
            }
            for (t in listOf("payment", "payment_backup", "shop_balance", "hardware_detail")) {
                try { db.execSQL("ALTER TABLE $t ADD COLUMN create_timestamp TEXT") } catch (_: Exception) {}
                try { db.execSQL("ALTER TABLE $t ADD COLUMN upd_timestamp TEXT") } catch (_: Exception) {}
            }
        }
        if (oldVersion < 3) {
            try { db.execSQL("ALTER TABLE subscription ADD COLUMN custom_rate REAL") } catch (_: Exception) {}
            try { db.execSQL("ALTER TABLE subscription ADD COLUMN active_yn INTEGER NOT NULL DEFAULT 1") } catch (_: Exception) {}
            try { db.execSQL("ALTER TABLE hardware_detail ADD COLUMN mac_address TEXT") } catch (_: Exception) {}
            try { db.execSQL("ALTER TABLE hardware_detail ADD COLUMN active_yn INTEGER NOT NULL DEFAULT 1") } catch (_: Exception) {}
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS app_settings (
                    key TEXT PRIMARY KEY,
                    value TEXT
                )
            """.trimIndent())
        }
        if (oldVersion < 4) {
            try { db.execSQL("ALTER TABLE customer ADD COLUMN external_id TEXT") } catch (_: Exception) {}
        }
        if (oldVersion < 5) {
            try { db.execSQL("ALTER TABLE customer ADD COLUMN is_deleted INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}
            try { db.execSQL("ALTER TABLE customer ADD COLUMN deleted_at TEXT") } catch (_: Exception) {}
            try { db.execSQL("ALTER TABLE product ADD COLUMN is_holiday INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS expense (
                    _id INTEGER PRIMARY KEY AUTOINCREMENT,
                    record_uuid TEXT,
                    dirty_yn INTEGER NOT NULL DEFAULT 1,
                    title TEXT NOT NULL,
                    category TEXT NOT NULL DEFAULT 'General',
                    amount REAL NOT NULL DEFAULT 0,
                    date TEXT NOT NULL,
                    note TEXT,
                    create_timestamp TEXT,
                    upd_timestamp TEXT
                )
            """.trimIndent())
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS complaint (
                    _id INTEGER PRIMARY KEY AUTOINCREMENT,
                    record_uuid TEXT,
                    dirty_yn INTEGER NOT NULL DEFAULT 1,
                    customer_id INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    description TEXT,
                    status TEXT NOT NULL DEFAULT 'Open',
                    created_at TEXT NOT NULL,
                    upd_timestamp TEXT,
                    FOREIGN KEY (customer_id) REFERENCES customer (_id)
                )
            """.trimIndent())
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS agent (
                    _id INTEGER PRIMARY KEY AUTOINCREMENT,
                    record_uuid TEXT,
                    dirty_yn INTEGER NOT NULL DEFAULT 1,
                    name TEXT NOT NULL,
                    phone TEXT,
                    pin TEXT,
                    active_yn INTEGER NOT NULL DEFAULT 1,
                    permissions_json TEXT NOT NULL,
                    create_timestamp TEXT,
                    upd_timestamp TEXT
                )
            """.trimIndent())
        }
    }
}
