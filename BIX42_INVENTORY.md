# Bix42 (`base_src/`) Full Structural Inventory

Generated locally by `scripts/scan_bix42.py` (zero-token static scan).

## Summary
- **Layouts**: 557
- **Menus**: 42
- **Activities**: 119
- **Retrofit Endpoints**: 207
- **SQLite Tables**: 9
- **RBAC / Preference Keys**: 28
- **Locales**: 9

## Locales (`strings.xml`)
| Locale | String Count |
| :--- | ---: |
| `en (default)` | 1707 |
| `bn` | 1127 |
| `gu` | 1101 |
| `hi` | 1460 |
| `kn` | 1092 |
| `ml` | 1092 |
| `mr` | 1092 |
| `ta` | 1092 |
| `te` | 1093 |

## SQLite Schema (`DbHelper.smali`)
### `customer`
```sql
CREATE TABLE customer (_id INTEGER PRIMARY KEY AUTOINCREMENT,server_cid INTEGER, full_name TEXT NOT NULL , remark TEXT , follow_up_date TEXT , follow_up_comments TEXT , bill_name TEXT NOT NULL , locality TEXT , seq_no REAL, email TEXT , mobile1 TEXT , mobile2 TEXT , billing_address TEXT , delivery_address TEXT , last_bill_date TEXT, last_bill_amount REAL, last_payment_timestamp TEXT, last_payment_amount REAL, last_payment_mode TEXT , balance_amount REAL, unbilled_amount REAL , unbilled_date TEXT , addition_source INTEGER, create_timestamp TEXT , upd_timestamp TEXT , bill_type INTEGER , bill_frequency INTEGER , generate_bill INTEGER , is_paid_online INTEGER , customer_delivery_charge_in_cur REAL, active_yn INTEGER NOT NULL, status_date TEXT , gst_no TEXT , igst_applicable INTEGER , security_deposit REAL NOT NULL , due_date TEXT , customer_code TEXT , latitude REAL, longitude REAL,  UNIQUE (full_name) ON CONFLICT IGNORE);
```
### `hardware_detail`
```sql
CREATE TABLE hardware_detail (_id INTEGER PRIMARY KEY AUTOINCREMENT,server_id INTEGER,c_id INTEGER,c_server_id TEXT ,stb_name TEXT, membership_no TEXT , stb_no TEXT, card_no TEXT, addition_source INTEGER ,  UNIQUE (server_id) ON CONFLICT IGNORE);
```
### `payment`
```sql
CREATE TABLE payment (_id INTEGER PRIMARY KEY AUTOINCREMENT,customer_id INTEGER,paid_amount REAL, discount REAL, payment_amount REAL, mode INTEGER, addition_source INTEGER, record_timestamp TEXT , source_name TEXT , comment TEXT , image_url TEXT , signature BLOB ,  FOREIGN KEY (customer_id) REFERENCES customer (_id) );
```
### `payment_backup`
```sql
CREATE TABLE payment_backup (_id INTEGER PRIMARY KEY AUTOINCREMENT,customer_id INTEGER,paid_amount REAL, discount REAL, payment_amount REAL, mode INTEGER, addition_source INTEGER, record_timestamp TEXT , source_name TEXT , comment TEXT , image_url TEXT , signature BLOB ,  FOREIGN KEY (customer_id) REFERENCES customer (_id) );
```
### `product`
```sql
CREATE TABLE product (_id INTEGER PRIMARY KEY AUTOINCREMENT,server_pid INTEGER , product_name TEXT NOT NULL, hsn_code TEXT , product_desc TEXT , create_timestamp TEXT, upd_timestamp TEXT, addition_source INTEGER, delivery_charge_in_cur  REAL, status_date TEXT , active_yn INTEGER NOT NULL, gst REAL , child_ids TEXT , genre TEXT , hd_sd TEXT , pay_fta TEXT , is_bouquet INTEGER , channel_price  REAL, broadcaster  TEXT, product_code  TEXT,  UNIQUE (product_name) ON CONFLICT IGNORE);
```
### `product_rate`
```sql
CREATE TABLE product_rate (_id INTEGER PRIMARY KEY AUTOINCREMENT,product_id INTEGER,frequency_id INTEGER, product_bill_type_id INTEGER, rate_amount REAL, start_date TEXT NOT NULL, end_date TEXT , addition_source INTEGER, create_timestamp TEXT, upd_timestamp TEXT,  FOREIGN KEY (product_id) REFERENCES product (_id) ) ;
```
### `shop_balance`
```sql
CREATE TABLE shop_balance (_id INTEGER PRIMARY KEY AUTOINCREMENT,customer_id INTEGER,payment_amount REAL, type INTEGER, record_timestamp TEXT , comment TEXT, image BLOB, date TEXT,  FOREIGN KEY (customer_id) REFERENCES customer (_id) );
```
### `subscription`
```sql
CREATE TABLE subscription (_id INTEGER PRIMARY KEY AUTOINCREMENT,customer_id INTEGER,product_id INTEGER,qty FLOAT, start_date TEXT NOT NULL, end_date TEXT , addition_source INTEGER, create_timestamp TEXT, upd_timestamp TEXT,  FOREIGN KEY (product_id) REFERENCES product (_id)  ,  FOREIGN KEY (customer_id) REFERENCES customer (_id) );
```
### `sync_log`
```sql
CREATE TABLE sync_log (_id INTEGER PRIMARY KEY AUTOINCREMENT,table_name TEXT,local_version INTEGER ,server_version INTEGER, last_sync_timestamp TEXT, last_sync_status INTEGER, create_timestamp TEXT, upd_timestamp TEXT  );
```

## RBAC & Preference Keys (`SharedPreferencesManager.smali`)
| Field | Key |
| :--- | :--- |
| `KEY_ADD_PRODUCT` | `KEY_ADD_PRODUCT` |
| `KEY_AUTOMATIC_BILLING` | `KEY_AUTOMATIC_BILLING` |
| `KEY_BILL_FREQUENCY` | `bill_frequency` |
| `KEY_BILL_TYPE` | `bill_type` |
| `KEY_CAN_ADD_CUSTOMER` | `add_customer` |
| `KEY_CAN_ADJUST_BALANCE` | `can_adjust_balance` |
| `KEY_CAN_BILL_EDIT` | `can_edit_bill` |
| `KEY_CAN_CHANGE_PAYMENT_DATE` | `KEY_CAN_CHANGE_PAYMENT_DATE` |
| `KEY_CAN_DELETE_BALANCE` | `can_delete_bill_or_payment` |
| `KEY_CAN_DELETE_CUSTOMER` | `delete_customer` |
| `KEY_CAN_EDIT_BILLING` | `edit_billing` |
| `KEY_CAN_EDIT_CUSTOMER` | `edit_customer` |
| `KEY_CAN_EDIT_CUSTOMER_STATUS` | `customer_status` |
| `KEY_CAN_GENERTAE_BILL` | `can_generate_bill` |
| `KEY_CAN_UPDATE_SUBSCRIPTION` | `update_sub` |
| `KEY_CHANGE_BILLING_DATES` | `change_billing_dates` |
| `KEY_COLLECT_PAYMEMT` | `KEY_COLLECT_PAYMEMT` |
| `KEY_CUSTOMER_ADD_TAPTARGET` | `CUSTOMER_ADD_TAP_TARGET` |
| `KEY_CUSTOMER_LIMIT` | `KEY_CUSTOMER_LIMIT` |
| `KEY_CUSTOMER_LIST_TAPTARGET` | `CUSTOMER_LIST_TAP_TARGET` |
| `KEY_DELETE_PRODUCT` | `KEY_DELETE_PRODUCT` |
| `KEY_EDIT_PRODUCT_DETAILS` | `KEY_EDIT_PRODUCT_DETAILS` |
| `KEY_EDIT_PRODUCT_RATE` | `KEY_EDIT_PRODUCT_RATE` |
| `KEY_GENERATE_BILL` | `generate_bill` |
| `KEY_PRODUCT_LIST_TAPTARGET` | `PRODUCT_LIST_TAP_TARGET` |
| `KEY_SHOW_MONTHLY_COLLECTION` | `KEY_SHOW_MONTHLY_COLLECTION` |
| `KEY_TAPTARGET_CUSTOMER_ADD` | `tap_target_customer_add` |
| `KEY_TAPTARGET_PAYMENT` | `tap_target_payment_counter` |

## Menus (`res/menu/*.xml`)
### `agent_customerdetail` (`base_src/res/menu/agent_customerdetail.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_balance_sheet` | `@string/balance_sheet` | `false` | `ifRoom` |
| `action_edit` | `@string/edit` | `true` | `ifRoom` |
| `action_delete` | `@string/btn_delete` | `false` | `ifRoom` |
### `agentdetail` (`base_src/res/menu/agentdetail.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_balance_sheet` | `@string/balance_sheet` | `false` | `ifRoom` |
| `action_edit` | `@string/edit` | `true` | `ifRoom` |
| `action_delete` | `@string/btn_delete` | `true` | `ifRoom` |
### `cablehomepage` (`base_src/res/menu/cablehomepage.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_desktop` | `@string/title_notification` | `true` | `always` |
| `action_youtube` | `@string/how_to_use` | `true` | `ifRoom` |
| `action_notificationBell` | `@string/title_notification` | `true` | `ifRoom` |
### `channel_request_menu` (`base_src/res/menu/channel_request_menu.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_detail` | `@string/customer` | `true` | `ifRoom` |
| `action_delete` | `@string/btn_delete` | `true` | `ifRoom` |
### `customer_detail_bottom` (`base_src/res/menu/customer_detail_bottom.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `balnaceSheet1` | `` | `true` | `ifRoom` |
| `balnaceSheet` | `@string/balance_history` | `true` | `ifRoom` |
| `balnaceSheet2` | `` | `true` | `ifRoom` |
### `customer_detail_menu` (`base_src/res/menu/customer_detail_menu.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_editDetail` | `@string/edit_details` | `true` | `never` |
| `action_editLocation` | `@string/updateLocation` | `true` | `never` |
| `action_qrcode` | `@string/qrcode` | `true` | `never` |
| `action_complaints` | `@string/label_complaint` | `true` | `never` |
| `action_delete` | `@string/btn_delete` | `true` | `never` |
### `customerdetail` (`base_src/res/menu/customerdetail.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_balance_sheet` | `@string/balance_sheet` | `false` | `ifRoom` |
| `action_edit` | `@string/edit` | `false` | `ifRoom` |
| `action_delete` | `@string/btn_delete` | `true` | `ifRoom` |
| `action_add_customer` | `@string/title_add_customer` | `false` | `always` |
### `home_ca` (`base_src/res/menu/home_ca.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `menu_customer` | `@string/customer` | `true` | `ifRoom` |
| `menu_summary` | `@string/summary` | `true` | `ifRoom` |
| `menu_expenses` | `@string/expense` | `false` | `ifRoom` |
| `menu_action` | `@string/action` | `true` | `ifRoom` |
| `menu_profile` | `@string/profile` | `false` | `ifRoom` |
### `home_menu` (`base_src/res/menu/home_menu.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `menu_product` | `@string/product` | `true` | `ifRoom` |
| `menu_customer` | `@string/customer` | `true` | `ifRoom` |
| `menu_summary` | `@string/summary` | `true` | `ifRoom` |
| `menu_action` | `@string/action` | `true` | `ifRoom` |
| `menu_profile` | `@string/profile` | `false` | `ifRoom` |
### `home_shop` (`base_src/res/menu/home_shop.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `menu_customer` | `@string/customer` | `true` | `ifRoom` |
| `menu_summary` | `@string/summary` | `true` | `ifRoom` |
| `tv_action` | `@string/action` | `true` | `ifRoom` |
| `menu_profile` | `@string/profile` | `false` | `ifRoom` |
### `home_water` (`base_src/res/menu/home_water.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `menu_plan` | `@string/plan` | `true` | `ifRoom` |
| `menu_customer` | `@string/customer` | `true` | `ifRoom` |
| `menu_summary` | `@string/summary` | `true` | `ifRoom` |
| `menu_action` | `@string/action` | `true` | `ifRoom` |
| `menu_profile` | `@string/profile` | `false` | `ifRoom` |
### `homepage` (`base_src/res/menu/homepage.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_notificationBell` | `@string/title_notification` | `true` | `ifRoom` |
### `image_menu` (`base_src/res/menu/image_menu.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `menu_download` | `@string/downloads` | `true` | `ifRoom` |
| `menu_share` | `@string/share_as` | `true` | `ifRoom` |
| `menu_expenses` | `@string/expense` | `false` | `ifRoom` |
### `menu_add_customer_new` (`base_src/res/menu/menu_add_customer_new.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_settings` | `@string/action_settings` | `true` | `never` |
### `menu_agent_activity` (`base_src/res/menu/menu_agent_activity.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_search` | `@string/filter` | `true` | `always` |
| `action_download` | `Search` | `false` | `always` |
### `menu_agent_summary` (`base_src/res/menu/menu_agent_summary.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_desktop` | `@string/title_notification` | `true` | `always` |
| `action_notification` | `@string/title_notification` | `true` | `always` |
| `action_complaints` | `@string/complaint_box` | `true` | `never` |
| `action_logout` | `@string/logout` | `true` | `never` |
### `menu_agent_user_list` (`base_src/res/menu/menu_agent_user_list.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_sort` | `@string/sort` | `true` | `always` |
| `action_filter` | `@string/filter` | `true` | `always` |
| `action_search` | `@string/search` | `true` | `always` |
| `action_complaints` | `@string/complaint_box` | `true` | `never` |
| `action_language` | `@string/choose_language` | `true` | `never` |
| `action_notification` | `@string/title_notification` | `true` | `never` |
| `action_export_db` | `Export DB` | `false` | `never` |
| `action_logout` | `@string/logout` | `true` | `never` |
### `menu_bucket` (`base_src/res/menu/menu_bucket.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `menu_add` | `@string/label_add_product` | `false` | `never` |
| `menu_changeDate` | `@string/change_date` | `false` | `never` |
| `action_search` | `@string/search` | `true` | `always` |
| `action_filter` | `@string/filter` | `false` | `always` |
### `menu_cable_plan_detail` (`base_src/res/menu/menu_cable_plan_detail.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_edit` | `@string/edit` | `false` | `ifRoom` |
| `action_delete` | `@string/btn_delete` | `true` | `ifRoom` |
| `action_checkUsers` | `@string/product_customer` | `false` | `ifRoom` |
### `menu_cable_plan_expandable_delete` (`base_src/res/menu/menu_cable_plan_expandable_delete.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `menu_add` | `@string/label_add_product` | `false` | `never` |
| `menu_changeDate` | `@string/change_date` | `false` | `never` |
| `action_searchExpand` | `@string/search` | `true` | `always` |
| `action_filter` | `@string/filter` | `true` | `ifRoom` |
### `menu_cable_plan_expandable_list_fragment` (`base_src/res/menu/menu_cable_plan_expandable_list_fragment.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_searchExpand` | `@string/search` | `true` | `always` |
| `action_filter` | `@string/filter` | `true` | `ifRoom` |
| `action_youtube` | `@string/how_to_use` | `true` | `ifRoom` |
| `action_delete` | `@string/btn_delete` | `true` | `ifRoom` |
| `action_refresh_prod` | `@string/action_prod_check` | `false` | `never` |
| `action_refresh` | `@string/action_refresh` | `true` | `never` |
| `action_notificationBell` | `@string/title_notification` | `true` | `ifRoom` |
### `menu_cable_plan_list_fragment` (`base_src/res/menu/menu_cable_plan_list_fragment.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_select_all` | `@string/btn_delete` | `true` | `always` |
| `action_delete` | `@string/btn_delete` | `true` | `always` |
| `action_filter` | `@string/filter` | `true` | `always` |
| `action_search_product` | `search` | `true` | `always` |
| `action_holiday_product` | `Holiday` | `true` | `always` |
| `action_refresh_prod` | `@string/action_prod_check` | `true` | `never` |
| `action_notificationBell` | `@string/title_notification` | `true` | `ifRoom` |
### `menu_expense` (`base_src/res/menu/menu_expense.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_delete` | `@string/btn_delete` | `true` | `always` |
| `action_move` | `@string/move` | `true` | `always` |
| `action_searchE` | `@string/search` | `true` | `always` |
| `action_filterE` | `@string/search` | `true` | `always` |
| `action_youtube` | `@string/how_to_use` | `true` | `ifRoom` |
| `action_bulk_edit` | `@string/bulkEdit` | `true` | `never` |
| `action_notificationBell` | `@string/title_notification` | `true` | `ifRoom` |
### `menu_filter` (`base_src/res/menu/menu_filter.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_reset` | `@string/Reset` | `true` | `always` |
### `menu_login_signup` (`base_src/res/menu/menu_login_signup.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_language` | `@string/choose_language` | `true` | `never` |
### `menu_new_product_detail` (`base_src/res/menu/menu_new_product_detail.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_edit` | `@string/edit` | `false` | `ifRoom` |
| `action_delete` | `@string/btn_delete` | `true` | `ifRoom` |
### `menu_notification_fragment` (`base_src/res/menu/menu_notification_fragment.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_search_notification` | `search` | `true` | `always` |
| `action_notificationBell` | `Notification` | `false` | `always` |
### `menu_print` (`base_src/res/menu/menu_print.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_print` | `@string/label_connection` | `true` | `always` |
### `menu_product_detail` (`base_src/res/menu/menu_product_detail.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_edit` | `@string/edit` | `true` | `ifRoom` |
| `action_delete` | `@string/btn_delete` | `true` | `ifRoom` |
### `menu_product_list_fragment` (`base_src/res/menu/menu_product_list_fragment.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_select_all` | `@string/btn_delete` | `true` | `always` |
| `action_delete` | `@string/btn_delete` | `true` | `always` |
| `action_search_product` | `search` | `true` | `always` |
| `action_refresh_prod` | `@string/label_check_this_month_billing` | `true` | `never` |
| `action_notificationBell` | `@string/title_notification` | `true` | `ifRoom` |
| `action_youtube` | `@string/how_to_use` | `true` | `ifRoom` |
### `menu_shop_list` (`base_src/res/menu/menu_shop_list.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_balance` | `@string/balance_stats` | `true` | `never` |
| `action_language` | `@string/choose_language` | `true` | `never` |
| `action_sign_text` | `@string/update_profile` | `true` | `never` |
| `action_automatic_bill` | `Automatic Bill` | `false` | `withText` |
| `action_logout` | `@string/logout` | `true` | `never` |
| `action_search` | `@string/search` | `false` | `always` |
| `action_notificationBell` | `@string/title_notification` | `true` | `always` |
### `menu_sp_transaction_fragment` (`base_src/res/menu/menu_sp_transaction_fragment.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_notificationBell` | `@string/title_notification` | `true` | `always` |
| `action_edit` | `Edit` | `true` | `always` |
### `menu_subscription` (`base_src/res/menu/menu_subscription.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_delete` | `@string/btn_delete` | `true` | `ifRoom` |
### `menu_subscription_add` (`base_src/res/menu/menu_subscription_add.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `menu_add` | `@string/label_add_product` | `true` | `never` |
| `save` | `@string/add` | `false` | `always` |
### `menu_summary_detail` (`base_src/res/menu/menu_summary_detail.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_date` | `Pick Date` | `true` | `always` |
| `agentWise` | `Agent Wise` | `true` | `always` |
### `menu_transacions` (`base_src/res/menu/menu_transacions.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_searchE` | `@string/search` | `true` | `always` |
| `action_filterE` | `@string/search` | `true` | `always` |
| `action_edit` | `@string/edit` | `true` | `always` |
### `menu_user_list` (`base_src/res/menu/menu_user_list.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_sortSF` | `@string/sort` | `true` | `ifRoom` |
| `action_filter` | `@string/filter` | `true` | `always` |
| `action_search` | `@string/search` | `true` | `always` |
| `action_youtube` | `@string/how_to_use` | `true` | `ifRoom` |
| `action_notificationBell` | `@string/title_notification` | `true` | `ifRoom` |
### `popup_menu` (`base_src/res/menu/popup_menu.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `call` | `@string/call` | `true` | `` |
| `delete` | `@string/btn_delete` | `true` | `` |
| `customerDetail` | `@string/customer_detail` | `true` | `` |
### `share` (`base_src/res/menu/share.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `share` | `@string/action_share` | `true` | `always` |
### `shop_customer_detail` (`base_src/res/menu/shop_customer_detail.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `action_deleteUser` | `Delete` | `true` | `always` |
| `action_editUser` | `Edit` | `false` | `always` |
### `show_add_balance_popu` (`base_src/res/menu/show_add_balance_popu.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `renew` | `@string/calculate_balance` | `true` | `never` |
| `renewFromToday` | `@string/renewFromToday` | `true` | `ifRoom` |
| `changeBalance` | `@string/changeBalance` | `true` | `never` |
### `water_menu_subscription_add` (`base_src/res/menu/water_menu_subscription_add.xml`)
| ID | Title | Visible | ShowAsAction |
| :--- | :--- | :--- | :--- |
| `menu_changeDate` | `@string/change_date` | `false` | `never` |
| `action_filter` | `@string/filter` | `false` | `always` |
| `menu_add` | `@string/label_add_product` | `true` | `never` |

## Activities (`AndroidManifest.xml`)
- `androidx.credentials.playservices.HiddenActivity`
- `androidx.test.core.app.InstrumentationActivityInvoker$BootstrapActivity`
- `androidx.test.core.app.InstrumentationActivityInvoker$EmptyActivity`
- `androidx.test.core.app.InstrumentationActivityInvoker$EmptyFloatingActivity`
- `com.google.android.gms.auth.api.signin.internal.SignInHubActivity`
- `com.google.android.gms.common.api.GoogleApiActivity`
- `com.google.android.play.core.common.PlayCoreDialogWrapperActivity`
- `com.google.firebase.auth.internal.GenericIdpActivity`
- `com.google.firebase.auth.internal.RecaptchaActivity`
- `com.journeyapps.barcodescanner.CaptureActivity`
- `com.merapaper.common.crop.CropImageActivity`
- `com.merapaper.merapaper.CableOperator.CableBalanceAdjustActivity`
- `com.merapaper.merapaper.CableOperator.CableCustomerStatusEdit`
- `com.merapaper.merapaper.CableOperator.CableDashboardActivity`
- `com.merapaper.merapaper.CableOperator.CablePlanRateEdit`
- `com.merapaper.merapaper.CableOperator.ImagePoupActivity`
- `com.merapaper.merapaper.CableOperator.RecycleBinActivity`
- `com.merapaper.merapaper.CollectionAgent.CACompliantActivity`
- `com.merapaper.merapaper.CollectionAgent.CADahsboardActivity`
- `com.merapaper.merapaper.ManageAgent.AddAgentActivity`
- `com.merapaper.merapaper.ManageAgent.AgentActivitiesActivity`
- `com.merapaper.merapaper.ManageAgent.AgentDetailActivity`
- `com.merapaper.merapaper.ManageAgent.AgentListActivity`
- `com.merapaper.merapaper.ManageAgent.BuyAgentActivity`
- `com.merapaper.merapaper.ManageAgent.ResetPasswordActivity`
- `com.merapaper.merapaper.NewsPaper.AddExpenseActivity`
- `com.merapaper.merapaper.NewsPaper.AreaWiseSubscriptionActivity`
- `com.merapaper.merapaper.NewsPaper.AreaWiseSubscriptionCustomerList`
- `com.merapaper.merapaper.NewsPaper.BalanceAdjustActivity`
- `com.merapaper.merapaper.NewsPaper.BalanceCalculateActivity`
- `com.merapaper.merapaper.NewsPaper.BalanceStatsActivity`
- `com.merapaper.merapaper.NewsPaper.BillShare`
- `com.merapaper.merapaper.NewsPaper.CredentialsActivity`
- `com.merapaper.merapaper.NewsPaper.CustomerBalanceDisplay`
- `com.merapaper.merapaper.NewsPaper.CustomerExtraRateEdit`
- `com.merapaper.merapaper.NewsPaper.CustomerProductActivity`
- `com.merapaper.merapaper.NewsPaper.DeliveryDataActivity`
- `com.merapaper.merapaper.NewsPaper.DesktopActivity`
- `com.merapaper.merapaper.NewsPaper.DownloadsActivity`
- `com.merapaper.merapaper.NewsPaper.ExpenseDetailActivity`
- `com.merapaper.merapaper.NewsPaper.ExportContacts`
- `com.merapaper.merapaper.NewsPaper.Forgot_Password`
- `com.merapaper.merapaper.NewsPaper.HomePageActivity`
- `com.merapaper.merapaper.NewsPaper.LanguageActivity`
- `com.merapaper.merapaper.NewsPaper.MapActivity`
- `com.merapaper.merapaper.NewsPaper.MyDownloads`
- `com.merapaper.merapaper.NewsPaper.MyReferralActivity`
- `com.merapaper.merapaper.NewsPaper.PaymentSummary`
- `com.merapaper.merapaper.NewsPaper.ProductDescEdit`
- `com.merapaper.merapaper.NewsPaper.ProductExtraRateEdit`
- `com.merapaper.merapaper.NewsPaper.ProductRateEdit`
- `com.merapaper.merapaper.NewsPaper.ProductwiseCustomerDetails`
- `com.merapaper.merapaper.NewsPaper.ProfileActivity`
- `com.merapaper.merapaper.NewsPaper.ReferralActivity`
- `com.merapaper.merapaper.NewsPaper.SplashActivity`
- `com.merapaper.merapaper.NewsPaper.TermsAndConditionActivity`
- `com.merapaper.merapaper.NewsPaper.TransactionChargeActivity`
- `com.merapaper.merapaper.NewsPaper.TransactionDetailActivity`
- `com.merapaper.merapaper.NewsPaper.TransactionDisplay`
- `com.merapaper.merapaper.NewsPaper.TransactionsActivity`
- `com.merapaper.merapaper.NewsPaper.UserHolidaysActivity`
- `com.merapaper.merapaper.NewsPaper.UserSettingActivity`
- `com.merapaper.merapaper.NewsPaper.VideoActivity`
- `com.merapaper.merapaper.NewsPaper.YouTubePlayActivity`
- `com.merapaper.merapaper.OtpAuthenticator.AndroidDatabaseManager`
- `com.merapaper.merapaper.OtpAuthenticator.CompleteProfileActivity`
- `com.merapaper.merapaper.OtpAuthenticator.LogInActivity`
- `com.merapaper.merapaper.ShopManager.AddShopCustomerActivity`
- `com.merapaper.merapaper.ShopManager.BillPreviewActivity`
- `com.merapaper.merapaper.ShopManager.PaymentPreviewActivity`
- `com.merapaper.merapaper.ShopManager.ShopBalanceStatsActivity`
- `com.merapaper.merapaper.ShopManager.ShopCustomerDetailActivity`
- `com.merapaper.merapaper.ShopManager.ShopCustomerDetailEdit`
- `com.merapaper.merapaper.ShopManager.ShopCustomerPaymentActivity`
- `com.merapaper.merapaper.ShopManager.ShopDahsboardActivity`
- `com.merapaper.merapaper.ShopManager.ShopNotificationActivity`
- `com.merapaper.merapaper.WaterSupplier.WaterBalanceAdjustActivity`
- `com.merapaper.merapaper.WaterSupplier.WaterBillShare`
- `com.merapaper.merapaper.WaterSupplier.WaterDashboardActivity`
- `com.merapaper.merapaper.WaterSupplier.WaterTransactionDisplay`
- `com.merapaper.merapaper.newui.AddCustomerNewActivity`
- `com.merapaper.merapaper.newui.AddOnBillActivity`
- `com.merapaper.merapaper.newui.AddProductNewActivity`
- `com.merapaper.merapaper.newui.AddRoleActivity`
- `com.merapaper.merapaper.newui.AddSubscriptionExpandViewActivity`
- `com.merapaper.merapaper.newui.AddSubscriptionsActivity`
- `com.merapaper.merapaper.newui.AppLockActivity`
- `com.merapaper.merapaper.newui.BulkEditExpenseActivity`
- `com.merapaper.merapaper.newui.BuyPremiumActivity`
- `com.merapaper.merapaper.newui.ChangeCustomerStatusActivity`
- `com.merapaper.merapaper.newui.CollectPaymentActivity`
- `com.merapaper.merapaper.newui.CollectionSummaryActivity`
- `com.merapaper.merapaper.newui.ComplaintDetailActivity`
- `com.merapaper.merapaper.newui.CropImageFram`
- `com.merapaper.merapaper.newui.CustomerDetailNewActivity`
- `com.merapaper.merapaper.newui.CustomerQueriesActivity`
- `com.merapaper.merapaper.newui.DailyPlanChangeActivity`
- `com.merapaper.merapaper.newui.DeleteProductsActivity`
- `com.merapaper.merapaper.newui.DialogRenewPayActivity`
- `com.merapaper.merapaper.newui.ExpenseActivity`
- `com.merapaper.merapaper.newui.NomineeActivity`
- `com.merapaper.merapaper.newui.OtherSettingActivity`
- `com.merapaper.merapaper.newui.PamphletActivity`
- `com.merapaper.merapaper.newui.PlanFilterActivity`
- `com.merapaper.merapaper.newui.PrintActivity`
- `com.merapaper.merapaper.newui.ProductDetailNewActivity`
- `com.merapaper.merapaper.newui.ProfileNewActivity`
- `com.merapaper.merapaper.newui.QRCodeGen`
- `com.merapaper.merapaper.newui.RaiseComplaintActivity`
- `com.merapaper.merapaper.newui.ShopPaymentActivity`
- `com.merapaper.merapaper.newui.ShowCommentActivity`
- `com.merapaper.merapaper.newui.SubscriptionCalendarActivity`
- `com.merapaper.merapaper.newui.SummaryDetailActivity`
- `com.merapaper.merapaper.newui.TransparentActivity`
- `com.merapaper.merapaper.newui.UpcomingRenewalActivity`
- `com.merapaper.merapaper.newui.UpdateBucketListActivity`
- `com.merapaper.merapaper.sister_company.AddSisterCompanyActivity`
- `com.merapaper.merapaper.sister_company.CompanyDetailActivity`
- `com.merapaper.merapaper.sister_company.CompanyListActivity`

## Retrofit Endpoints (`UserListInterface*.smali`)
| Method | Path | RPC | Source |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/users/create-customer-comment` | `AddComplaintComment` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/users/add-message` | `AddCompliant` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/rent/customers/electricity/bill` | `AddElectrictyBill` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customers/followup-update` | `AddFollowUp` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/generate-bill` | `AgentBillDisplayServerbyDate` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/customers/show-bill` | `AgentBillDisplayServerbyID` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/save-generated-bill` | `AgentBillSaveServer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/delete-customers` | `AgentDeleteCustomer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/delete-subscriptions` | `AgentDeleteSubscription` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/payments/summary-area` | `AgentGetPaymentModesArea` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/customers/show-payment` | `AgentPaymentDisplayServer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/users/complete-assign-agent` | `AssignAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/auth/login` | `AuthResponseReceived` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/bix/login` | `AuthResponseReceived` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/balance/adjust` | `BalanceAdjustServer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/balance/generatebill` | `BillDisplayServerbyDate` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/balance/generatebill-from-date` | `BillDisplayServerbyFromDate` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/generate-bill-from` | `BillDisplayServerbyFromDateAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/balance/bill` | `BillDisplayServerbyID` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/balance/savebill` | `BillSaveServer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/cable/balance/adjust` | `CableBalanceAdjustServer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/cable/customers/delete` | `CableDeleteCustomer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/cable/products/delete` | `CableDeleteMultipleProducts` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/cable/subscriptions/delete` | `CableDeleteSubscription` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/users/clear-token` | `ClearServerFbToken` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/cable/customerstatus/update` | `CustomerStatusUpdateServer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/update-customer-status` | `CustomerStatusUpdateServerAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/users/expense/bulk-delete-category` | `DeleteBulkExpenseFromServer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customers/delete` | `DeleteCustomer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/users/expense/delete` | `DeleteExpenseFromServer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/products/delete` | `DeleteMultipleProducts` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/subscriptions/delete` | `DeleteSubscription` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/users/archive-messages` | `DeleteSubscriptionRequesr` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/users/get-new-all-plans` | `FetchAllPlans` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/users/expense/categories` | `FetchCategories` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customerstatus/index` | `FetchCustomerStatus` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/bix/get-role-display-keys` | `FetchDisplayKey` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/productstatus/index` | `FetchProductStatus` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/profile/index` | `FetchProfile` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/profile/index` | `FetchProfileAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/users/get-renewal-payment-link` | `FetchRenewalPaymentLink` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/user/user-suite-commission` | `FetchSuiteCommision` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customerstatus/on-todays-holiday` | `FetchTodayHoliday` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/auth/refresh-token` | `FetchToken` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/userstatus/index` | `FetchUserStatus` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customers/show-cus-docs` | `GetDocuments` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/password/otp` | `GetOTP` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/payments/summary-area` | `GetPaymentModesArea` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/payments/summary-area` | `GetPaymentModesAreaOfAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/users/get-outgoing-detail` | `GetTransDetaiTwo` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/users/get-incoming-detail` | `GetTransDetail` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/users/expense/bulk-move-category` | `MoveBulkExpenseFromServer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/balance/payment` | `PaymentDisplayServer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/cable/products/edit-bouqet` | `ProductBucketListUpdate` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customers/remove-cus-docs` | `RemoveDocuments` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/password/reset` | `ResetPwd` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/users/get-branch-params` | `SendBranchParams` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/users/store-rating` | `SendRating` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/users/set-token` | `SendTokenToServer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/users/send-info` | `SendVersionToServer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/shopkeeper/bill-payment-detail` | `ShopCustomerBalanceSheet` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/updateprofile` | `UpdateAccountDetail` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/updateprofile` | `UpdateAccountDetailNew` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/user/update-user-account-details` | `UpdateCredentialsNew` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customerstatus/update` | `UpdateCustomerStatus` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customerstatus/bulk-update` | `UpdateCustomerStatusAttendance` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/rent/customers/update-electricity-details` | `UpdateElectrictyDetail` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/productstatus/update` | `UpdateProductStatus` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/user/verify-upi` | `UpdateUpi` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/userstatus/update` | `UpdateUserStatus` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/water/balance/adjust` | `WaterBalanceAdjustServer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/water/customers/delete` | `WaterDeleteCustomer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/water/products/delete` | `WaterDeleteMultipleProducts` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/water/subscriptions/delete` | `WaterDeleteSubscription` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/store` | `addAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/company/add` | `addCompany` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customers/add-cus-docs` | `addCustomerDocData` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/users/multi-login-add` | `addRole` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/customers/payment-link` | `agentGetPaymentLink` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/customers/show-latest-bill` | `agentGetScreenShotBill` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/report/bulk-renew` | `bulkRenew` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/cable/customers/payment-link` | `cableGetPaymentLink` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/cable/users/refresh-product-bill` | `cableRefreshProdBill` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customers/is-bill-available` | `checkBillAvailability` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/customers/bill-existence` | `checkBillAvailabilityAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/cable/customers/is-bill-available` | `checkBillAvailabilityCable` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/water/customers/is-bill-available` | `checkBillAvailabilityWater` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/auth/add-user-details` | `completeProfile` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/delete` | `deleteAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/subscriptions/delete` | `deleteAllSubscriptions` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/balance/delete-bill-payment` | `deleteBillPayment` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/company/company-delete` | `deleteCompany` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/cable/customers/delete-hardware-details` | `deleteHardwareDetails` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/customers/active-inactive-excel` | `downloadActiveInactiveCustomer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/show-agent-activities` | `downloadActivity` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/report/detail-dashboard-stats` | `downloadSummaryDetail` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/show-summary-detail` | `downloadSummaryDetailAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/balance/download-reports` | `downloadXl` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customers/check-unique-hardware-details` | `duplicateHardwareDetails` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/users/expense/index?page=1` | `expenseIndexExcel` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/balance/payment-link-without-renew` | `getAdvancePaymentLink` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/get-available-permissions` | `getAgentAllPermission` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/get-complaints` | `getAgentComplaints` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/count` | `getAgentCount` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/payment-summary-stats` | `getAgentDataDashboardStats` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/get-user-permissions` | `getAgentPermssions` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/user-agent/summary-collection` | `getAgentSummaryDetail` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/index` | `getAgentsList` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/subscription/dates-all-subscriptions` | `getAllSubscriptionOfRange` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/report/detail-dashboard-stats` | `getAreaDashboardStats` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/show-summary-detail` | `getAreaDashboardStatsAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/company/index` | `getCompanysList` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/users/get-customer-comment` | `getComplaintComments` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/show-summary-detail` | `getCustomerProduct` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/report/detail-dashboard-stats` | `getCustomerProductDashboardStats` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/subscription/subs-all-detail-page` | `getCustomerSubscriptionDetail` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/subscription/subs-all` | `getCustomerSubscriptionNew` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/report/dashboard-stats-improved` | `getDashboardStats` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/summary/show` | `getDashboardStatsAgentSummaryShow` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/report/detail-dashboard-stats` | `getDeliveryApi` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/show-summary-detail` | `getDeliveryDataApiAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/users/get-complaint-strings` | `getDemoComplaints` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/balance/reports` | `getFileNames` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/referrer/count-index` | `getInviteStat` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/auth/logout-info` | `getLogoutStatus` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/customers/payment-link` | `getPaymentLink` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/payment-link` | `getPaymentLink` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/company/payment-link` | `getPaymentLinkCompany` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/balance/latest-payment` | `getReceiptId` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/balance/latest-bill` | `getScreenShotBill` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customers/get-server-date-time` | `getServerTime` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/shopkeeper/shop-summary` | `getShopDashboardStats` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/report/detail-dashboard-stats` | `getSummaryDetail` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/show-summary-detail` | `getSummaryDetailAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customers/get-followup-customer` | `getSummaryDetailFollow` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/customers/get-followup-customer` | `getSummaryDetailFollowAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/report/detail-dashboard-stats` | `getSummaryDetailOutstanding` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/show-summary-detail` | `getSummaryDetailOutstandingAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/shopkeeper/shop-summary-detail` | `getSummaryDetailOutstandingShopKeeper` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/shopkeeper/shop-summary-detail` | `getSummaryDetailShopkeeper` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `GET` | `/currency/details` | `getcurrency` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/give-permissions` | `givePermssions` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/deal` | `ref_earnings` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/users/refresh-product-bill` | `refreshProdBill` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/customers/remove-cus-image` | `removeCustomerImage` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/customers/remove-cus-image` | `removeCustomerImageAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/reset-password` | `resetAgentPassword` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/company/password/reset` | `resetCompanyPassword` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customers/restore-customer` | `restoreCustomer` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/balance/save-edited-bill` | `saveGeneratedBill` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/save-generated-bill` | `saveGeneratedBillAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/user/restore-user-for-freshchat` | `sendRestoreFreshChat` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/subscriptions/store-fixed` | `storeFixAmountSubscription` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/company/login` | `switchCompanyLogin` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/users/user-switch-role` | `switchRole` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/users/multi-login-switch-auth` | `switchRoleLogIn` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/update` | `updateAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/update-complaint-status` | `updateAgentComplaintStatus` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/agent-status` | `updateAgentStatus` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/customers/update-bill-date` | `updateBillDate` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/company/update` | `updateCompany` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/users/update-message` | `updateComplaintMessage` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/users/update-complaint-status` | `updateComplaintStatus` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customers/update-cus-docs` | `updateCustomerDocData` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customers/update-cus-image` | `updateCustomerImageData` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/customers/update-cus-image` | `updateCustomerImageDataAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/cable/customers/edit-hardware-details` | `updateHardwareDetails` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/customers/lat-long-update` | `updateLocation` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/agent/customers/lat-long-update` | `updateLocationAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/auth/update-role-in-new-user` | `updateRoleInNewUser` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/subscriptions/store` | `updateSubscriptions` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/customers/add-cus-image` | `uploadCustomerImageData` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/users/expense/with-image-add` | `uploadImage` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/shopkeeper/bill-payment-store-with-img` | `uploadImageBill` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/image-upload` | `uploadImageData` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/signature-image-upload` | `uploadImageDataSignature` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/auth/logout` | `userLogout` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/users/all-agent-logout` | `userLogoutAgent` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/auth/verify-otp` | `verifyOtp` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/bix/verify-otp` | `verifyOtpBix` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/bix/signup` | `verifyUserExist` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/auth/verify-user-exist` | `verifyUserExist` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/water/customers/payment-link` | `waterGetPaymentLink` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `api/water/users/refresh-product-bill` | `waterRefreshProdBill` | `base_src/smali_classes5/com/merapaper/common/Interfaces/UserListInterfaceCommon.smali` |
| `POST` | `/api/agent/customers/get-hardware-details` | `AgentHardwareDetailApi` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/customers/store` | `CustomerAddServer` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/customerextrarates/update` | `CustomerExtrasUpdateServer` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/customers/index` | `CustomerGetServer` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/cable/customers/get-hardware-details` | `CustomerHardwareDetailApi` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/customers/update` | `CustomerUpdate` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/agent/customers/update` | `CustomerUpdateAgent` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/cable/customers/update` | `CustomerUpdateCable` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/water/customers/update` | `CustomerUpdateWater` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/customers/get-delete-customers` | `GetDeleteCustomerFromServer` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/payments/store` | `PaymentAddServerSingleSync` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/products/store` | `ProductAddServer` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/products/index` | `ProductDescGetServer` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/products/update` | `ProductDescUpdate` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/cable/products/update` | `ProductDescUpdateCable` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/water/products/update` | `ProductDescUpdateWater` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/productextrarates/update` | `ProductExtrasUpdateServer` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/productrates/newupdate` | `ProductRateUpdateServer` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/productrates/store` | `ProductRatesAddServer` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/productrates/index` | `ProductRatesGetServer` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/shopkeeper/bill-payment-store` | `ShopBalanceAddServer` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/subscriptions/store` | `SubscriptionAddServer` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |
| `POST` | `/api/subscriptions/index` | `SubscriptionGetServer` | `base_src/smali_classes5/com/merapaper/merapaper/service/UserListInterface.smali` |

## Smali Packages (`com/merapaper`)
| Package | Classes |
| :--- | ---: |
| `common/model` | 162 |
| `merapaper/NewsPaper` | 86 |
| `merapaper/newui` | 67 |
| `merapaper/Adapter` | 55 |
| `common/async` | 39 |
| `common/util` | 39 |
| `merapaper/sync` | 37 |
| `merapaper/CableOperator` | 20 |
| `common/crop` | 17 |
| `common/widget` | 16 |
| `merapaper/ShopManager` | 16 |
| `merapaper/WaterSupplier` | 16 |
| `common/livebuspackage` | 11 |
| `merapaper/Dialog` | 11 |
| `common/model/SummaryDetail` | 7 |
| `common/model/WholePaymentModeNew` | 7 |
| `merapaper/ManageAgent` | 7 |
| `merapaper/service` | 7 |
| `common/Interfaces` | 5 |
| `common/bt_printer` | 5 |
| `common/qrcode` | 5 |
| `merapaper/fcm` | 5 |
| `common/collectionitempicker` | 4 |
| `common/model/ProfileModelNew` | 4 |
| `merapaper/CollectionAgent` | 4 |
| `merapaper/OtpAuthenticator` | 4 |
| `common` | 3 |
| `common/model/AgentActivity` | 3 |
| `common/model/AgentPermissions` | 3 |
| `common/model/SummaryStats` | 3 |
| `merapaper` | 3 |
| `merapaper/WorkManager` | 3 |
| `merapaper/data` | 3 |
| `merapaper/sister_company` | 3 |
| `common/feature/agentactivity` | 2 |
| `common/model/Balance` | 2 |
| `common/model/DeleteBillRequest` | 2 |
| `common/model/ExpenseIndex` | 2 |
| `common/model/StorePayment` | 2 |
| `common/model/TransactionsIndex` | 2 |
| `common/model/UpdateProfile` | 2 |
| `common/model/UploadImageResponse` | 2 |
| `merapaper/CheckAblePackageView` | 1 |

## Layouts (`res/layout/*.xml`)
### `abc_action_bar_title_item` (`base_src/res/layout/abc_action_bar_title_item.xml`)
_No interactive widgets or includes_
### `abc_action_bar_up_container` (`base_src/res/layout/abc_action_bar_up_container.xml`)
_No interactive widgets or includes_
### `abc_action_menu_item_layout` (`base_src/res/layout/abc_action_menu_item_layout.xml`)
_No interactive widgets or includes_
### `abc_action_menu_layout` (`base_src/res/layout/abc_action_menu_layout.xml`)
_No interactive widgets or includes_
### `abc_action_mode_bar` (`base_src/res/layout/abc_action_mode_bar.xml`)
_No interactive widgets or includes_
### `abc_action_mode_close_item_material` (`base_src/res/layout/abc_action_mode_close_item_material.xml`)
_No interactive widgets or includes_
### `abc_activity_chooser_view` (`base_src/res/layout/abc_activity_chooser_view.xml`)
_No interactive widgets or includes_
### `abc_activity_chooser_view_list_item` (`base_src/res/layout/abc_activity_chooser_view_list_item.xml`)
_No interactive widgets or includes_
### `abc_alert_dialog_button_bar_material` (`base_src/res/layout/abc_alert_dialog_button_bar_material.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `button3` | `` | `` |
| `Button` | `button2` | `` | `` |
| `Button` | `button1` | `` | `` |
### `abc_alert_dialog_material` (`base_src/res/layout/abc_alert_dialog_material.xml`)
- **Includes**: `abc_alert_dialog_button_bar_material`, `abc_alert_dialog_title_material`
### `abc_alert_dialog_title_material` (`base_src/res/layout/abc_alert_dialog_title_material.xml`)
_No interactive widgets or includes_
### `abc_cascading_menu_item_layout` (`base_src/res/layout/abc_cascading_menu_item_layout.xml`)
_No interactive widgets or includes_
### `abc_dialog_title_material` (`base_src/res/layout/abc_dialog_title_material.xml`)
- **Includes**: `abc_screen_content_include`
### `abc_expanded_menu_layout` (`base_src/res/layout/abc_expanded_menu_layout.xml`)
_No interactive widgets or includes_
### `abc_list_menu_item_checkbox` (`base_src/res/layout/abc_list_menu_item_checkbox.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `CheckBox` | `checkbox` | `` | `` |
### `abc_list_menu_item_icon` (`base_src/res/layout/abc_list_menu_item_icon.xml`)
_No interactive widgets or includes_
### `abc_list_menu_item_layout` (`base_src/res/layout/abc_list_menu_item_layout.xml`)
_No interactive widgets or includes_
### `abc_list_menu_item_radio` (`base_src/res/layout/abc_list_menu_item_radio.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RadioButton` | `radio` | `` | `` |
### `abc_popup_menu_header_item_layout` (`base_src/res/layout/abc_popup_menu_header_item_layout.xml`)
_No interactive widgets or includes_
### `abc_popup_menu_item_layout` (`base_src/res/layout/abc_popup_menu_item_layout.xml`)
_No interactive widgets or includes_
### `abc_screen_content_include` (`base_src/res/layout/abc_screen_content_include.xml`)
_No interactive widgets or includes_
### `abc_screen_simple` (`base_src/res/layout/abc_screen_simple.xml`)
- **Includes**: `abc_screen_content_include`
### `abc_screen_simple_overlay_action_mode` (`base_src/res/layout/abc_screen_simple_overlay_action_mode.xml`)
- **Includes**: `abc_screen_content_include`
### `abc_screen_toolbar` (`base_src/res/layout/abc_screen_toolbar.xml`)
- **Includes**: `abc_screen_content_include`
### `abc_search_dropdown_item_icons_2line` (`base_src/res/layout/abc_search_dropdown_item_icons_2line.xml`)
_No interactive widgets or includes_
### `abc_search_view` (`base_src/res/layout/abc_search_view.xml`)
_No interactive widgets or includes_
### `abc_select_dialog_material` (`base_src/res/layout/abc_select_dialog_material.xml`)
_No interactive widgets or includes_
### `abc_tooltip` (`base_src/res/layout/abc_tooltip.xml`)
_No interactive widgets or includes_
### `account_refer_layout` (`base_src/res/layout/account_refer_layout.xml`)
_No interactive widgets or includes_
### `action_view` (`base_src/res/layout/action_view.xml`)
_No interactive widgets or includes_
### `activity_add_agent` (`base_src/res/layout/activity_add_agent.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `tv_name` | `@string/name` | `` |
| `AutoCompleteTextView` | `tv_mobile` | `@string/mobile` | `` |
| `EditText` | `tv_password` | `@string/password` | `` |
| `CheckBox` | `checkBox1` | `@string/all` | `gone` |
### `activity_add_customer_new` (`base_src/res/layout/activity_add_customer_new.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `AppCompatButton` | `btn_save` | `@string/add` | `` |
| `AutoCompleteTextView` | `pcd_actv_locality` | `@string/billing_area_optional` | `` |
| `Spinner` | `spn_agents_area` | `` | `gone` |
| `EditText` | `et_remark` | `@string/remarkOptional` | `` |
| `EditText` | `et_seq_no` | `@string/bill_no` | `` |
| `EditText` | `et_bill_name` | `@string/customer_billing_name_required` | `` |
| `EditText` | `et_email` | `@string/email` | `` |
| `EditText` | `et_customer_code` | `@string/customer_code` | `` |
| `EditText` | `et_securityDeposit` | `@string/security_deposit` | `` |
| `EditText` | `et_gst_number` | `@string/gst_number` | `` |
| `EditText` | `et_delivery_address` | `@string/flatAddress` | `` |
| `AppCompatEditText` | `et_opening_amount` | `@string/amount` | `` |
| `Button` | `iv_addSetupBoxNumber` | `@string/add` | `` |
| `RecyclerView` | `rcv_setupboxNumber` | `` | `` |
| `RecyclerView` | `rcv_document` | `` | `` |
### `activity_add_expense` (`base_src/res/layout/activity_add_expense.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_paid_amt` | `0` | `` |
| `EditText` | `ed_comment` | `@string/addtitle` | `` |
| `Spinner` | `spinner1` | `` | `` |
| `EditText` | `otherEdt` | `@string/type_expense_type` | `gone` |
### `activity_add_on_bill` (`base_src/res/layout/activity_add_on_bill.xml`)
_No interactive widgets or includes_
### `activity_add_product_new` (`base_src/res/layout/activity_add_product_new.xml`)
- **Includes**: `partial_product_rate`, `view_product_additional_discount`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Spinner` | `sp_productType` | `` | `` |
| `EditText` | `et_product_name` | `@string/product_name_required` | `` |
| `Spinner` | `sp_genre_value` | `` | `` |
| `EditText` | `et_product_code` | `@string/product_code` | `visible` |
| `EditText` | `et_hsn_code` | `@string/hsnCode` | `gone` |
| `RadioGroup` | `rg_hd_sd` | `` | `` |
| `RadioButton` | `rb_sd` | `@string/sdChannel` | `` |
| `RadioButton` | `rb_hd` | `@string/hdChannel` | `` |
| `EditText` | `et_tax_value` | `@string/label_total_tax_percentage` | `gone` |
| `Spinner` | `et_gst_value` | `` | `` |
| `AppCompatButton` | `btn_save` | `@string/save` | `` |
### `activity_add_role` (`base_src/res/layout/activity_add_role.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_roles` | `` | `` |
| `Button` | `bt_role_next` | `@string/add` | `visible` |
### `activity_add_shop_customer` (`base_src/res/layout/activity_add_shop_customer.xml`)
- **Includes**: `content_add_shop_customer`
### `activity_add_sister_company` (`base_src/res/layout/activity_add_sister_company.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_company_name_sis` | `` | `` |
| `EditText` | `et_distributer_name_sis` | `` | `gone` |
| `EditText` | `et_mobile_sis` | `` | `` |
| `EditText` | `et_password_sis` | `` | `` |
| `EditText` | `et_address_sis` | `` | `` |
| `EditText` | `et_city_sis` | `` | `` |
| `EditText` | `et_state_sis` | `` | `` |
### `activity_add_subscription_expand_view` (`base_src/res/layout/activity_add_subscription_expand_view.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `TabLayout` | `tab_layout` | `` | `` |
### `activity_add_subscriptions` (`base_src/res/layout/activity_add_subscriptions.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `TabLayout` | `tab_layout` | `` | `` |
### `activity_agent_activities` (`base_src/res/layout/activity_agent_activities.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `searchView` | `@string/search` | `` |
| `Spinner` | `spin_month` | `` | `` |
| `RecyclerView` | `lv_notification` | `` | `` |
### `activity_agent_detail` (`base_src/res/layout/activity_agent_detail.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `lv_permissions` | `` | `` |
| `RecyclerView` | `lv_area` | `` | `` |
### `activity_agent_list` (`base_src/res/layout/activity_agent_list.xml`)
_No interactive widgets or includes_
### `activity_app_lock` (`base_src/res/layout/activity_app_lock.xml`)
- **Includes**: `content_app_lock`
### `activity_area_wise_customer_subscription` (`base_src/res/layout/activity_area_wise_customer_subscription.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_plan` | `` | `` |
### `activity_area_wise_subscription` (`base_src/res/layout/activity_area_wise_subscription.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_plan` | `` | `` |
### `activity_balance_adjust` (`base_src/res/layout/activity_balance_adjust.xml`)
_No interactive widgets or includes_
### `activity_balance_calculate` (`base_src/res/layout/activity_balance_calculate.xml`)
- **Includes**: `partial_date_display`, `partial_item_display`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Spinner` | `spn_period` | `` | `` |
| `Button` | `fcd_bt_record_payment` | `@string/check_bill` | `` |
### `activity_balance_display` (`base_src/res/layout/activity_balance_display.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `lv_balance` | `` | `gone` |
| `RecyclerView` | `recycler_shopBalanceList` | `` | `visible` |
### `activity_balance_stats` (`base_src/res/layout/activity_balance_stats.xml`)
- **Includes**: `partial_balance_stats`, `partial_horizontal_black_line`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btn_get_area_balance` | `@string/area_wise_stats` | `` |
### `activity_bill_preview` (`base_src/res/layout/activity_bill_preview.xml`)
- **Includes**: `partial_icon`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `bdf_btn_edit_bill` | `@string/edit_bill` | `` |
| `Button` | `bdf_btn_generate` | `@string/generate_bill` | `` |
| `Button` | `bdf_btn_generate_collectPay` | `@string/generateBillandCollectPayment` | `gone` |
### `activity_bill_share` (`base_src/res/layout/activity_bill_share.xml`)
_No interactive widgets or includes_
### `activity_bucket_list` (`base_src/res/layout/activity_bucket_list.xml`)
- **Includes**: `content_bucket_list`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `AppCompatButton` | `btn_CreatePackage` | `@string/label_create_package` | `` |
### `activity_bulk_edit` (`base_src/res/layout/activity_bulk_edit.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btn_move` | `@string/move` | `` |
| `Button` | `btn_delete` | `@string/btn_delete` | `` |
### `activity_buy_agent` (`base_src/res/layout/activity_buy_agent.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `tv_quantity` | `1` | `` |
| `Button` | `bt_pay` | `` | `` |
### `activity_buy_premium_new` (`base_src/res/layout/activity_buy_premium_new.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `add_buy_1` | `@string/buy` | `` |
| `Button` | `add_buy_2` | `@string/buy` | `` |
| `Button` | `add_buy_3` | `@string/buy` | `` |
| `Button` | `add_buy_4` | `@string/buy` | `` |
| `Button` | `add_buy_5` | `@string/buy` | `` |
| `Button` | `add_buy_6` | `@string/buy` | `` |
| `Button` | `buy` | `@string/buyPremiumPlan` | `` |
### `activity_ca_dahsboard` (`base_src/res/layout/activity_ca_dahsboard.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `BottomNavigationView` | `navigation` | `` | `` |
| `FloatingActionButton` | `fab` | `` | `gone` |
### `activity_cable_dashboard` (`base_src/res/layout/activity_cable_dashboard.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `BottomNavigationView` | `navigation` | `` | `` |
### `activity_cable_plan_name_desc_edit` (`base_src/res/layout/activity_cable_plan_name_desc_edit.xml`)
- **Includes**: `partial_cable_plan_desc`, `partial_cancel_save`
### `activity_cable_plan_rate_edit` (`base_src/res/layout/activity_cable_plan_rate_edit.xml`)
- **Includes**: `partial_cable_product_rate`, `partial_date_display`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btn_save` | `@string/save` | `` |
### `activity_cable_plan_status_edit` (`base_src/res/layout/activity_cable_plan_status_edit.xml`)
- **Includes**: `partial_cancel_save`, `partial_date_display`
### `activity_cable_subscription_add_listwise` (`base_src/res/layout/activity_cable_subscription_add_listwise.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `productList` | `` | `` |
| `Button` | `bt_continue` | `@string/save` | `` |
### `activity_cacompliant` (`base_src/res/layout/activity_cacompliant.xml`)
- **Includes**: `content_cacompliant`
### `activity_calendar` (`base_src/res/layout/activity_calendar.xml`)
_No interactive widgets or includes_
### `activity_change_customer_status` (`base_src/res/layout/activity_change_customer_status.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btn_cancel` | `@string/cancel` | `` |
| `Button` | `btn_update` | `@string/next_step` | `` |
### `activity_collection_summary` (`base_src/res/layout/activity_collection_summary.xml`)
- **Includes**: `layout_empty_view`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `AppCompatButton` | `btn_renew` | `@string/label_renew` | `gone` |
### `activity_company_detail` (`base_src/res/layout/activity_company_detail.xml`)
_No interactive widgets or includes_
### `activity_company_list` (`base_src/res/layout/activity_company_list.xml`)
_No interactive widgets or includes_
### `activity_complaint_box` (`base_src/res/layout/activity_complaint_box.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_complaint` | `` | `` |
### `activity_complaint_detail` (`base_src/res/layout/activity_complaint_detail.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rcv_setupboxNumber` | `` | `visible` |
### `activity_credentials_new` (`base_src/res/layout/activity_credentials_new.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_upi_id` | `@string/upi_id_hint` | `` |
| `EditText` | `et_acc_no` | `@string/accountNumber` | `` |
| `EditText` | `et_ifsc` | `@string/ifsc_code` | `` |
| `EditText` | `et_bank_acc_name` | `@string/bank_acc_name` | `` |
| `EditText` | `et_bank_email` | `@string/email` | `` |
| `EditText` | `et_bank_pan` | `@string/pancardNumber` | `` |
| `CheckBox` | `cb_accept_terms` | `` | `` |
### `activity_customer_detail_new` (`base_src/res/layout/activity_customer_detail_new.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `TabLayout` | `tab_layout` | `` | `` |
| `BottomNavigationView` | `navigation` | `` | `` |
### `activity_customer_disable` (`base_src/res/layout/activity_customer_disable.xml`)
- **Includes**: `partial_cancel_save`, `partial_date_display`
### `activity_customer_extra_rate_edit` (`base_src/res/layout/activity_customer_extra_rate_edit.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Spinner` | `aepr_sp_month_view` | `` | `` |
| `Spinner` | `aepr_sp_year_view` | `` | `` |
| `Button` | `` | `@string/next_step` | `` |
| `EditText` | `per_et_del_chrg_mnth` | `0` | `` |
| `RadioGroup` | `rg_charge_option` | `` | `` |
| `RadioButton` | `rb_additional` | `@string/delivery` | `` |
| `RadioButton` | `rb_discount` | `@string/discount` | `` |
| `Button` | `btn_save` | `@string/save` | `` |
| `Button` | `` | `@string/label_update` | `` |
### `activity_customer_queries` (`base_src/res/layout/activity_customer_queries.xml`)
- **Includes**: `content_customer_queries`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `TabLayout` | `tabs` | `` | `` |
### `activity_daily_plan_change` (`base_src/res/layout/activity_daily_plan_change.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `TabLayout` | `tab_layout` | `` | `` |
### `activity_delete_products` (`base_src/res/layout/activity_delete_products.xml`)
- **Includes**: `content_delete_products`
### `activity_delivery_data` (`base_src/res/layout/activity_delivery_data.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_plan` | `` | `` |
### `activity_desktop` (`base_src/res/layout/activity_desktop.xml`)
_No interactive widgets or includes_
### `activity_dialog_renew_pay` (`base_src/res/layout/activity_dialog_renew_pay.xml`)
_No interactive widgets or includes_
### `activity_downloads` (`base_src/res/layout/activity_downloads.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_downloads` | `` | `` |
### `activity_expense` (`base_src/res/layout/activity_expense.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `filter` | `` | `` |
### `activity_expense_detail` (`base_src/res/layout/activity_expense_detail.xml`)
_No interactive widgets or includes_
### `activity_export_contacts` (`base_src/res/layout/activity_export_contacts.xml`)
- **Includes**: `partial_cancel_save`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `SwitchCompat` | `switch_export_contact` | `` | `` |
### `activity_forgot_password` (`base_src/res/layout/activity_forgot_password.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `TextInputEditText` | `mobile_no` | `@string/username_phone_number` | `` |
| `TextInputEditText` | `et_otp` | `@string/enter_your_otp` | `` |
| `TextInputEditText` | `et_password` | `@string/password` | `` |
| `TextInputEditText` | `et_re_password` | `@string/confirm_password` | `` |
| `Button` | `btn_submit` | `@string/reset` | `` |
### `activity_home_page` (`base_src/res/layout/activity_home_page.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `BottomNavigationView` | `navigation` | `` | `` |
### `activity_invite_dialog` (`base_src/res/layout/activity_invite_dialog.xml`)
_No interactive widgets or includes_
### `activity_language` (`base_src/res/layout/activity_language.xml`)
- **Includes**: `partial_horizontal_grey_line`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `CheckBox` | `cbHindi` | `@string/hindi` | `` |
| `CheckBox` | `cbEnglish` | `@string/english` | `` |
| `CheckBox` | `cbMarathi` | `@string/marathi` | `` |
| `CheckBox` | `cbTelugu` | `@string/telugu` | `` |
### `activity_language_change` (`base_src/res/layout/activity_language_change.xml`)
_No interactive widgets or includes_
### `activity_loan` (`base_src/res/layout/activity_loan.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `bt_role_next` | `Apply Now` | `visible` |
### `activity_log_in` (`base_src/res/layout/activity_log_in.xml`)
- **Includes**: `fragment_enter_mobile`, `fragment_select_role`, `fragment_verify_otp`
### `activity_map` (`base_src/res/layout/activity_map.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `bt_save` | `@string/save` | `visible` |
### `activity_modes` (`base_src/res/layout/activity_modes.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btn_from_date` | `` | `` |
| `Button` | `btn_to_date` | `` | `` |
| `Button` | `fcd_bt_record_payment` | `@string/get_summary` | `` |
### `activity_my_referral` (`base_src/res/layout/activity_my_referral.xml`)
- **Includes**: `content_my_referral`
### `activity_nominee` (`base_src/res/layout/activity_nominee.xml`)
- **Includes**: `content_nominee`
### `activity_office_timing` (`base_src/res/layout/activity_office_timing.xml`)
- **Includes**: `content_office_timing`
### `activity_other_setting` (`base_src/res/layout/activity_other_setting.xml`)
_No interactive widgets or includes_
### `activity_pager_detail` (`base_src/res/layout/activity_pager_detail.xml`)
_No interactive widgets or includes_
### `activity_pamphlet` (`base_src/res/layout/activity_pamphlet.xml`)
- **Includes**: `content_pamphlet`
### `activity_payment_activity` (`base_src/res/layout/activity_payment_activity.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_paid_amt` | `0` | `` |
| `EditText` | `et_dis_amt` | `0` | `` |
### `activity_payment_shop` (`base_src/res/layout/activity_payment_shop.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_paid_amt` | `0` | `` |
| `EditText` | `et_comment` | `@string/enterHint` | `gone` |
### `activity_payment_summary` (`base_src/res/layout/activity_payment_summary.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btn_from_date` | `` | `` |
| `Button` | `btn_to_date` | `` | `` |
| `Button` | `fcd_bt_record_payment` | `@string/get_summary` | `` |
### `activity_payments_transaction` (`base_src/res/layout/activity_payments_transaction.xml`)
_No interactive widgets or includes_
### `activity_permission_description` (`base_src/res/layout/activity_permission_description.xml`)
_No interactive widgets or includes_
### `activity_plan_filter` (`base_src/res/layout/activity_plan_filter.xml`)
- **Includes**: `content_plan_filter`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `applyFilter` | `@string/apply` | `` |
### `activity_preview_payment` (`base_src/res/layout/activity_preview_payment.xml`)
- **Includes**: `partial_horizontal_black_line`
### `activity_print` (`base_src/res/layout/activity_print.xml`)
_No interactive widgets or includes_
### `activity_product_add` (`base_src/res/layout/activity_product_add.xml`)
- **Includes**: `partial_cancel_save`, `partial_extra_rate`, `partial_product_desc`, `partial_product_rate`
### `activity_product_desc_edit` (`base_src/res/layout/activity_product_desc_edit.xml`)
- **Includes**: `partial_cancel_save`, `partial_product_gst_desc`
### `activity_product_detail` (`base_src/res/layout/activity_product_detail.xml`)
- **Includes**: `content_product_detail`
### `activity_product_detail_new` (`base_src/res/layout/activity_product_detail_new.xml`)
- **Includes**: `content_product_detail_new`
### `activity_product_disable` (`base_src/res/layout/activity_product_disable.xml`)
- **Includes**: `partial_cancel_save`, `partial_date_display`
### `activity_product_extra_rate_edit` (`base_src/res/layout/activity_product_extra_rate_edit.xml`)
- **Includes**: `partial_cancel_save`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Spinner` | `aepr_sp_month_view` | `` | `` |
| `Spinner` | `aepr_sp_year_view` | `` | `` |
| `EditText` | `per_et_del_chrg_mnth` | `0` | `` |
| `RadioGroup` | `rg_charge_option` | `` | `` |
| `RadioButton` | `UCrs` | `@string/delivery` | `` |
| `RadioButton` | `rb_discount` | `@string/discount` | `` |
### `activity_product_rate_edit` (`base_src/res/layout/activity_product_rate_edit.xml`)
- **Includes**: `partial_date_display`, `partial_product_rate`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `` | `@string/next_step` | `` |
| `Button` | `btn_save` | `@string/save` | `` |
### `activity_productwise_customer_details` (`base_src/res/layout/activity_productwise_customer_details.xml`)
_No interactive widgets or includes_
### `activity_profile` (`base_src/res/layout/activity_profile.xml`)
_No interactive widgets or includes_
### `activity_profile_new` (`base_src/res/layout/activity_profile_new.xml`)
_No interactive widgets or includes_
### `activity_qr_code` (`base_src/res/layout/activity_qr_code.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `TabLayout` | `tab_layout` | `` | `` |
### `activity_raise_complaint` (`base_src/res/layout/activity_raise_complaint.xml`)
_No interactive widgets or includes_
### `activity_recycle_bin` (`base_src/res/layout/activity_recycle_bin.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_search` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rv_recycleView` | `` | `visible` |
### `activity_referral` (`base_src/res/layout/activity_referral.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `iv_whatsap` | `@string/shareonWhatsApp` | `gone` |
| `Button` | `iv_whatsapBusiness` | `@string/shareonWhatsAppBusiness` | `gone` |
### `activity_reminder` (`base_src/res/layout/activity_reminder.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Spinner` | `monthTitle` | `MONTH` | `` |
| `Spinner` | `yearTitle` | `2014` | `` |
| `RecyclerView` | `rv_calendar` | `` | `` |
| `RecyclerView` | `rv_subscription` | `` | `` |
| `FloatingActionButton` | `fab_reminder` | `` | `` |
### `activity_report` (`base_src/res/layout/activity_report.xml`)
_No interactive widgets or includes_
### `activity_reset_password` (`base_src/res/layout/activity_reset_password.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `tv_password` | `` | `` |
| `EditText` | `tv_cpassword` | `` | `` |
| `Button` | `bt_reset` | `@string/reset` | `` |
### `activity_shop_balance` (`base_src/res/layout/activity_shop_balance.xml`)
- **Includes**: `content_shop_balance`
### `activity_shop_customer_detail` (`base_src/res/layout/activity_shop_customer_detail.xml`)
- **Includes**: `content_shop_customer_detail`
### `activity_shop_customer_detail_edit` (`base_src/res/layout/activity_shop_customer_detail_edit.xml`)
- **Includes**: `partial_shop_customer_desc`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `AppCompatButton` | `btn_save` | `@string/label_update` | `` |
### `activity_shop_dahsboard` (`base_src/res/layout/activity_shop_dahsboard.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `BottomNavigationView` | `navigation` | `` | `` |
| `FloatingActionButton` | `fab` | `` | `gone` |
### `activity_shop_notification` (`base_src/res/layout/activity_shop_notification.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_searchSection` | `@string/please_type_for_search` | `` |
### `activity_show_all_settop_box` (`base_src/res/layout/activity_show_all_settop_box.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_settop_detail` | `` | `` |
### `activity_show_comment` (`base_src/res/layout/activity_show_comment.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_complaint` | `` | `` |
### `activity_splash` (`base_src/res/layout/activity_splash.xml`)
_No interactive widgets or includes_
### `activity_subscription_add_listwise` (`base_src/res/layout/activity_subscription_add_listwise.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `productList` | `` | `` |
| `Button` | `bt_continue` | `@string/save` | `` |
### `activity_subscription_calendar` (`base_src/res/layout/activity_subscription_calendar.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `FloatingActionButton` | `tv_next` | `` | `gone` |
### `activity_summary_detail` (`base_src/res/layout/activity_summary_detail.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `TabLayout` | `tab_layout` | `` | `` |
### `activity_summary_upcoming` (`base_src/res/layout/activity_summary_upcoming.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `TabLayout` | `tab_layout` | `` | `` |
### `activity_terms_and_condition` (`base_src/res/layout/activity_terms_and_condition.xml`)
_No interactive widgets or includes_
### `activity_transaction_charge` (`base_src/res/layout/activity_transaction_charge.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `TabLayout` | `tabs` | `` | `` |
| `Button` | `btn_transaction` | `@string/getPremium` | `` |
### `activity_transaction_detail` (`base_src/res/layout/activity_transaction_detail.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btn_Premuim` | `@string/GETPREMIUMFORCHARGE` | `` |
| `Button` | `btn_gotocustomer` | `@string/GOTOCUSTOMER` | `` |
| `RecyclerView` | `lv_balance` | `` | `visible` |
### `activity_transaction_display` (`base_src/res/layout/activity_transaction_display.xml`)
_No interactive widgets or includes_
### `activity_transactions` (`base_src/res/layout/activity_transactions.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `searchView` | `@string/search` | `` |
| `RecyclerView` | `rv_transaction` | `` | `` |
### `activity_user_holidays` (`base_src/res/layout/activity_user_holidays.xml`)
_No interactive widgets or includes_
### `activity_user_setting` (`base_src/res/layout/activity_user_setting.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RadioGroup` | `rg_gstType` | `` | `` |
| `RadioButton` | `rb_noGST` | `@string/label_no_gst` | `` |
| `RadioButton` | `rb_CSGST` | `@string/cgst_sgst_des_rb` | `` |
| `RadioButton` | `rb_IGST` | `@string/igst_des_rb` | `` |
| `RadioGroup` | `rg_type` | `` | `` |
| `RadioButton` | `rb_post` | `@string/postpaid` | `` |
| `RadioButton` | `rb_pre` | `@string/prepaid` | `` |
| `CheckBox` | `chk_generate` | `@string/generate_bill_save` | `gone` |
| `RadioButton` | `rb_monthly` | `@string/every_month` | `` |
| `RadioButton` | `rb_custom` | `@string/every` | `` |
| `EditText` | `et_days` | `30` | `` |
| `RadioButton` | `rb_mmth_to_mnth` | `@string/every` | `` |
| `EditText` | `et_months` | `1` | `` |
| `RadioButton` | `rb_recordDate` | `@string/showDataonRecordDate` | `` |
| `RadioButton` | `rb_createDate` | `@string/showDataonCreateDate` | `` |
| `EditText` | `et_pref_mobile` | `` | `` |
| `EditText` | `et_pref_name` | `` | `` |
| `EditText` | `et_sig_text` | `@string/msg` | `` |
| `SwitchCompat` | `aswitch` | `` | `` |
| `AppCompatButton` | `btn_save` | `@string/save` | `` |
### `activity_video` (`base_src/res/layout/activity_video.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `TabLayout` | `tab_layout` | `` | `` |
### `activity_water_dashboard` (`base_src/res/layout/activity_water_dashboard.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `BottomNavigationView` | `navigation` | `` | `` |
| `FloatingActionButton` | `fab_cust` | `` | `gone` |
### `activity_you_tube_play` (`base_src/res/layout/activity_you_tube_play.xml`)
_No interactive widgets or includes_
### `add_subscription_item` (`base_src/res/layout/add_subscription_item.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `tv_quantity` | `0` | `` |
### `adv_payment_link_fragment` (`base_src/res/layout/adv_payment_link_fragment.xml`)
- **Includes**: `partial_icon`
### `alert_dialog` (`base_src/res/layout/alert_dialog.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `cancel_button` | `@string/dialog_cancel` | `gone` |
| `Button` | `confirm_button` | `@string/dialog_ok` | `` |
### `autocomplete_list_item` (`base_src/res/layout/autocomplete_list_item.xml`)
_No interactive widgets or includes_
### `banner` (`base_src/res/layout/banner.xml`)
_No interactive widgets or includes_
### `bill_frag2` (`base_src/res/layout/bill_frag2.xml`)
- **Includes**: `partial_horizontal_black_line`, `partial_icon`, `partial_product_gst`, `partial_product_main_subtotal`, `partial_product_subtotal`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `bdf_btn_edit_bill` | `@string/edit_bill` | `` |
| `Button` | `bdf_btn_generate` | `@string/generate_bill` | `` |
### `bottom_sheet_expese` (`base_src/res/layout/bottom_sheet_expese.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `searchView` | `@string/search` | `` |
### `bottom_sheet_filter` (`base_src/res/layout/bottom_sheet_filter.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RadioGroup` | `ll_PaymentType` | `` | `visible` |
| `RadioButton` | `cb_Paid` | `@string/paid` | `` |
| `RadioButton` | `cb_Unpaid` | `@string/unpaid` | `` |
| `RadioButton` | `cb_Advnace` | `@string/advance` | `` |
| `RadioGroup` | `rbg_PaymentMode` | `` | `gone` |
| `RadioButton` | `rb_Online` | `@string/online` | `` |
| `RadioButton` | `rb_Offline` | `@string/offline` | `` |
| `RadioGroup` | `rbg_CustomerStatus` | `` | `gone` |
| `RadioButton` | `rb_Active` | `@string/active` | `` |
| `RadioButton` | `rb_InActive` | `@string/label_inactive` | `` |
| `CheckBox` | `cb_dueDate` | `@string/dueDate` | `` |
| `RadioGroup` | `ll_followup` | `` | `gone` |
| `RadioButton` | `cb_today` | `@string/today` | `` |
| `RadioButton` | `cb_tomorrow` | `@string/tomorrow` | `` |
| `RadioButton` | `cb_thismonth` | `@string/thismonth` | `` |
| `RadioButton` | `cb_nodate` | `@string/dateNotSetyet` | `` |
| `RadioButton` | `cb_custom` | `@string/custom` | `` |
| `RecyclerView` | `area_list_view` | `` | `` |
### `bottomsheet_billing_detail` (`base_src/res/layout/bottomsheet_billing_detail.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_amount` | `0` | `` |
| `CheckBox` | `chk_generate` | `@string/generate_bill_save` | `gone` |
| `RadioButton` | `rb_monthly` | `@string/every_month` | `` |
| `RadioButton` | `rb_custom` | `@string/every` | `` |
| `EditText` | `et_days` | `30` | `` |
| `RadioButton` | `rb_mmth_to_mnth` | `@string/every` | `` |
| `Spinner` | `et_months` | `1` | `` |
| `RadioGroup` | `rg_gstType` | `` | `` |
| `RadioButton` | `rb_noGST` | `@string/label_no_gst` | `` |
| `RadioButton` | `rb_CSGST` | `@string/cgst_sgst_des_rb` | `` |
| `RadioButton` | `rb_IGST` | `@string/igst_des_rb` | `` |
### `bottomsheet_whatsapp_share` (`base_src/res/layout/bottomsheet_whatsapp_share.xml`)
_No interactive widgets or includes_
### `bottomsheet_whatsapp_share_both` (`base_src/res/layout/bottomsheet_whatsapp_share_both.xml`)
_No interactive widgets or includes_
### `bottosheet_review_popup` (`base_src/res/layout/bottosheet_review_popup.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_review` | `@string/anyOtherSuggestions` | `` |
| `Button` | `b_submit` | `@string/submit` | `` |
### `browser_actions_context_menu_page` (`base_src/res/layout/browser_actions_context_menu_page.xml`)
_No interactive widgets or includes_
### `browser_actions_context_menu_row` (`base_src/res/layout/browser_actions_context_menu_row.xml`)
_No interactive widgets or includes_
### `call_or_message` (`base_src/res/layout/call_or_message.xml`)
- **Includes**: `partial_horizontal_grey_line`
### `card` (`base_src/res/layout/card.xml`)
- **Includes**: `card_portrait_inner`
### `card_item` (`base_src/res/layout/card_item.xml`)
_No interactive widgets or includes_
### `card_portrait_inner` (`base_src/res/layout/card_portrait_inner.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `secondary_button` | `` | `` |
| `Button` | `primary_button` | `` | `` |
### `category_item` (`base_src/res/layout/category_item.xml`)
_No interactive widgets or includes_
### `change_subscription_item` (`base_src/res/layout/change_subscription_item.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `tv_quantity` | `0` | `` |
### `collection_filter` (`base_src/res/layout/collection_filter.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RadioGroup` | `rg` | `` | `` |
| `RadioButton` | `rb_createDate` | `@string/showDataonCreateDate` | `` |
| `RadioButton` | `rb_recordDate` | `@string/showDataonRecordDate` | `` |
| `RecyclerView` | `agent_list_view` | `` | `` |
| `RecyclerView` | `area_list_view` | `` | `` |
| `RecyclerView` | `mode_list_view` | `` | `` |
### `company_list_item` (`base_src/res/layout/company_list_item.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btn_switch` | `@string/switchKey` | `visible` |
| `Button` | `btn_detail` | `@string/detail_text` | `visible` |
### `contact_list_item` (`base_src/res/layout/contact_list_item.xml`)
_No interactive widgets or includes_
### `content_action` (`base_src/res/layout/content_action.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `TabLayout` | `tab_layout` | `` | `` |
### `content_add_product_new` (`base_src/res/layout/content_add_product_new.xml`)
- **Includes**: `partial_product_rate`, `view_product_additional_discount`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_product_name` | `@string/product_name_required` | `` |
| `Spinner` | `sp_genre_value` | `` | `` |
| `RadioGroup` | `rg_hd_sd` | `` | `` |
| `RadioButton` | `rb_sd` | `@string/sdChannel` | `` |
| `RadioButton` | `rb_hd` | `@string/hdChannel` | `` |
| `RadioGroup` | `rg_channel_bouquet` | `` | `` |
| `RadioButton` | `rb_channel` | `@string/channel` | `` |
| `RadioButton` | `rb_bouquet` | `@string/bouquets` | `` |
| `Spinner` | `et_gst_value` | `` | `` |
### `content_add_shop_customer` (`base_src/res/layout/content_add_shop_customer.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `AutoCompleteTextView` | `et_cust_name` | `@string/customer_name_required` | `` |
| `AutoCompleteTextView` | `et_Mobile_sp` | `@string/mobile_number_1` | `` |
| `EditText` | `et_address_sp` | `@string/address` | `` |
| `AppCompatButton` | `btn_save_shop_customer` | `@string/add` | `` |
### `content_agent_customer_detail` (`base_src/res/layout/content_agent_customer_detail.xml`)
_No interactive widgets or includes_
### `content_app_lock` (`base_src/res/layout/content_app_lock.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `SwitchCompat` | `switch_lockApp` | `` | `` |
### `content_bucket_list` (`base_src/res/layout/content_bucket_list.xml`)
_No interactive widgets or includes_
### `content_cacompliant` (`base_src/res/layout/content_cacompliant.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_complaint` | `` | `` |
### `content_change_customer_status` (`base_src/res/layout/content_change_customer_status.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btn_cancel` | `@string/cancel` | `` |
| `Button` | `btn_update` | `@string/next_step` | `` |
### `content_company_list` (`base_src/res/layout/content_company_list.xml`)
_No interactive widgets or includes_
### `content_customer_queries` (`base_src/res/layout/content_customer_queries.xml`)
_No interactive widgets or includes_
### `content_delete_products` (`base_src/res/layout/content_delete_products.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_searchSection` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rv_bouquet` | `` | `` |
| `RecyclerView` | `rv_payedChannels` | `` | `` |
| `RecyclerView` | `rv_free_channels` | `` | `` |
### `content_dialog_renew_pay` (`base_src/res/layout/content_dialog_renew_pay.xml`)
_No interactive widgets or includes_
### `content_my_referral` (`base_src/res/layout/content_my_referral.xml`)
_No interactive widgets or includes_
### `content_nominee` (`base_src/res/layout/content_nominee.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_nominee_name` | `@string/name` | `` |
| `EditText` | `et_number` | `@string/mobile_number` | `` |
| `EditText` | `et_address` | `@string/address` | `` |
| `Spinner` | `sp_relation` | `` | `` |
| `AppCompatButton` | `` | `@string/save` | `` |
### `content_office_timing` (`base_src/res/layout/content_office_timing.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `AppCompatButton` | `btn_save` | `@string/save` | `` |
### `content_pamphlet` (`base_src/res/layout/content_pamphlet.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `tv_title_business` | `@string/android_animations_lib_name` | `` |
| `EditText` | `et_heading_1` | `@string/catalog_shop_heading1` | `` |
| `EditText` | `et_heading_theme_2` | `@string/catalog_shop_heading1` | `` |
| `EditText` | `et_heading_2` | `@string/catalog_shop_heading2` | `` |
| `EditText` | `tv_contact` | `\ 7877979631` | `` |
| `EditText` | `tv_banner` | `@string/cable_free_banner` | `gone` |
| `EditText` | `businessName` | `@string/business_name_label` | `` |
| `EditText` | `tagline` | `@string/yourShopTagline` | `` |
| `EditText` | `address` | `@string/enteryourAddressHere` | `` |
| `EditText` | `name` | `@string/ownerName` | `` |
| `EditText` | `tv_phoneNumber` | `@string/enteryourphonenumber` | `` |
| `EditText` | `emailAddress` | `@string/emailAddressOptional` | `` |
### `content_plan_filter` (`base_src/res/layout/content_plan_filter.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RadioGroup` | `rbg_channelType` | `` | `` |
| `RadioButton` | `rb_hd` | `@string/hdChannel` | `` |
| `RadioButton` | `rb_sd` | `@string/sdChannel` | `` |
| `RadioGroup` | `rbg_channelPayType` | `` | `` |
| `RadioButton` | `rb_payed` | `@string/pay` | `` |
| `RadioButton` | `rb_FTA` | `@string/FTAFreetoAir` | `` |
| `RadioGroup` | `rbg_channelBouquet` | `` | `` |
| `RadioButton` | `rb_bouquet` | `@string/packagesOnly` | `` |
| `RadioButton` | `rb_channelOnly` | `@string/channelsOnly` | `` |
### `content_product_detail` (`base_src/res/layout/content_product_detail.xml`)
_No interactive widgets or includes_
### `content_product_detail_new` (`base_src/res/layout/content_product_detail_new.xml`)
_No interactive widgets or includes_
### `content_shop_balance` (`base_src/res/layout/content_shop_balance.xml`)
- **Includes**: `partial_balance_stats`, `partial_horizontal_black_line`
### `content_shop_customer_detail` (`base_src/res/layout/content_shop_customer_detail.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_cust_name` | `@string/customer_name_required` | `` |
| `EditText` | `et_Mobile_sp` | `@string/mobile_number` | `` |
| `EditText` | `et_Mobile_sp2` | `@string/mobile_number` | `` |
| `EditText` | `et_email_sp` | `@string/email` | `` |
| `EditText` | `et_address_sp` | `@string/address` | `` |
| `Button` | `btn_date_picker` | `` | `` |
| `EditText` | `tv_msg` | `@string/type_amount_msg` | `` |
| `EditText` | `tv_comment` | `@string/type_comment` | `` |
| `Button` | `btn_addBillShopCustomer` | `@string/addBill` | `` |
| `Button` | `btn_addPaymentShopCustomer` | `@string/takePayment` | `` |
| `RecyclerView` | `recycler_shopBalanceList` | `` | `visible` |
### `content_shop_dahsboard` (`base_src/res/layout/content_shop_dahsboard.xml`)
_No interactive widgets or includes_
### `content_shop_notification` (`base_src/res/layout/content_shop_notification.xml`)
_No interactive widgets or includes_
### `copy_payment_display_new` (`base_src/res/layout/copy_payment_display_new.xml`)
- **Includes**: `partial_horizontal_black_line`, `partial_icon`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Spinner` | `spn_card_stb` | `` | `` |
### `crop_image_activity` (`base_src/res/layout/crop_image_activity.xml`)
_No interactive widgets or includes_
### `crop_image_view` (`base_src/res/layout/crop_image_view.xml`)
_No interactive widgets or includes_
### `cropimagefram` (`base_src/res/layout/cropimagefram.xml`)
_No interactive widgets or includes_
### `custom_calendar_layout` (`base_src/res/layout/custom_calendar_layout.xml`)
- **Includes**: `custom_calendar_title_layout`, `custom_calendar_weeks_layout`, `roboto_calendar_week_1`, `roboto_calendar_week_2`, `roboto_calendar_week_3`, `roboto_calendar_week_4`, `roboto_calendar_week_5`, `roboto_calendar_week_6`
### `custom_calendar_layout_new` (`base_src/res/layout/custom_calendar_layout_new.xml`)
- **Includes**: `custom_calendar_title_layout`, `custom_calendar_weeks_layout`
### `custom_calendar_title_layout` (`base_src/res/layout/custom_calendar_title_layout.xml`)
_No interactive widgets or includes_
### `custom_calendar_weeks_layout` (`base_src/res/layout/custom_calendar_weeks_layout.xml`)
_No interactive widgets or includes_
### `custom_dialog` (`base_src/res/layout/custom_dialog.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `dialog_button` | ` Ok ` | `` |
### `date_view` (`base_src/res/layout/date_view.xml`)
_No interactive widgets or includes_
### `date_view_small` (`base_src/res/layout/date_view_small.xml`)
_No interactive widgets or includes_
### `delete_expese` (`base_src/res/layout/delete_expese.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Spinner` | `spinner` | `` | `` |
| `Button` | `cancel` | `@string/btn_cancel` | `` |
| `Button` | `btn_delete` | `@string/btn_delete` | `` |
### `design_bottom_navigation_item` (`base_src/res/layout/design_bottom_navigation_item.xml`)
_No interactive widgets or includes_
### `design_bottom_sheet_dialog` (`base_src/res/layout/design_bottom_sheet_dialog.xml`)
_No interactive widgets or includes_
### `design_layout_snackbar` (`base_src/res/layout/design_layout_snackbar.xml`)
_No interactive widgets or includes_
### `design_layout_snackbar_include` (`base_src/res/layout/design_layout_snackbar_include.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `snackbar_action` | `` | `gone` |
### `design_layout_tab_icon` (`base_src/res/layout/design_layout_tab_icon.xml`)
_No interactive widgets or includes_
### `design_layout_tab_text` (`base_src/res/layout/design_layout_tab_text.xml`)
_No interactive widgets or includes_
### `design_menu_item_action_area` (`base_src/res/layout/design_menu_item_action_area.xml`)
_No interactive widgets or includes_
### `design_navigation_item` (`base_src/res/layout/design_navigation_item.xml`)
_No interactive widgets or includes_
### `design_navigation_item_header` (`base_src/res/layout/design_navigation_item_header.xml`)
_No interactive widgets or includes_
### `design_navigation_item_separator` (`base_src/res/layout/design_navigation_item_separator.xml`)
_No interactive widgets or includes_
### `design_navigation_item_subheader` (`base_src/res/layout/design_navigation_item_subheader.xml`)
_No interactive widgets or includes_
### `design_navigation_menu` (`base_src/res/layout/design_navigation_menu.xml`)
_No interactive widgets or includes_
### `design_navigation_menu_item` (`base_src/res/layout/design_navigation_menu_item.xml`)
_No interactive widgets or includes_
### `design_text_input_end_icon` (`base_src/res/layout/design_text_input_end_icon.xml`)
_No interactive widgets or includes_
### `design_text_input_start_icon` (`base_src/res/layout/design_text_input_start_icon.xml`)
_No interactive widgets or includes_
### `device_list` (`base_src/res/layout/device_list.xml`)
_No interactive widgets or includes_
### `device_name` (`base_src/res/layout/device_name.xml`)
_No interactive widgets or includes_
### `dialog_add_balance` (`base_src/res/layout/dialog_add_balance.xml`)
_No interactive widgets or includes_
### `dialog_add_bill` (`base_src/res/layout/dialog_add_bill.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_price` | `@string/type_amount_msg` | `` |
| `EditText` | `et_comment` | `@string/type_comment` | `` |
| `Button` | `btn_addBillShopCustomer` | `@string/title_bill` | `` |
| `Button` | `btn_addPaymentShopCustomer` | `@string/title_payment` | `` |
### `dialog_add_compliant` (`base_src/res/layout/dialog_add_compliant.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_msg` | `@string/please_type_your_complaint_here` | `` |
| `Spinner` | `spn_agents` | `` | `` |
### `dialog_add_hardware_detail` (`base_src/res/layout/dialog_add_hardware_detail.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_setupboxName` | `` | `visible` |
| `EditText` | `et_numberValue` | `` | `` |
| `EditText` | `et_cardNumber` | `` | `` |
| `EditText` | `et_membershipNumber` | `` | `` |
| `Button` | `bt_add` | `@string/add` | `` |
### `dialog_add_role` (`base_src/res/layout/dialog_add_role.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RadioGroup` | `rg_businessType` | `` | `` |
| `RadioButton` | `rb_newspaper` | `@string/newspaper` | `` |
| `RadioButton` | `rb_cable` | `@string/cable` | `` |
| `RadioButton` | `rb_internet` | `@string/internet_provider` | `` |
| `RadioButton` | `rb_milkman` | `@string/milkman` | `visible` |
| `RadioButton` | `rb_water` | `@string/water_delivery` | `gone` |
| `RadioButton` | `rb_tiffen` | `@string/tiffin` | `visible` |
| `RadioButton` | `rb_water_supplier` | `@string/water_supplier` | `` |
| `RadioButton` | `rb_shopkeeper` | `@string/shopkeeper` | `` |
| `RadioButton` | `rb_gym` | `@string/gym` | `` |
| `RadioButton` | `rb_coaching` | `@string/coaching_class` | `` |
### `dialog_call` (`base_src/res/layout/dialog_call.xml`)
_No interactive widgets or includes_
### `dialog_call_and_share` (`base_src/res/layout/dialog_call_and_share.xml`)
_No interactive widgets or includes_
### `dialog_communicate` (`base_src/res/layout/dialog_communicate.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Spinner` | `spn_mobile_no` | `` | `` |
### `dialog_date_picker` (`base_src/res/layout/dialog_date_picker.xml`)
_No interactive widgets or includes_
### `dialog_edit_bill` (`base_src/res/layout/dialog_edit_bill.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_item` | `@string/items` | `` |
| `EditText` | `et_amount` | `@string/amount` | `` |
| `RecyclerView` | `rv_items` | `` | `` |
### `dialog_expense` (`base_src/res/layout/dialog_expense.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btn_date_picker` | `` | `` |
| `EditText` | `tv_msg` | `@string/type_amount_msg` | `` |
| `AutoCompleteTextView` | `tv_item` | `@string/type_expense_type` | `` |
| `EditText` | `et_comment` | `@string/type_comment` | `gone` |
| `EditText` | `` | `@string/type_comment` | `` |
### `dialog_holiday` (`base_src/res/layout/dialog_holiday.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `CheckBox` | `cb_setDefault` | `@string/setfordefault` | `gone` |
| `CheckBox` | `cb_isChange` | `` | `visible` |
| `Button` | `btn_cancel` | `@string/cancel` | `` |
| `Button` | `btn_update` | `@string/next_step` | `` |
### `dialog_image` (`base_src/res/layout/dialog_image.xml`)
_No interactive widgets or includes_
### `dialog_integration_validator` (`base_src/res/layout/dialog_integration_validator.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `export_logs_button` | `Export Logs` | `` |
| `Button` | `test_deep_linking_button` | `Test Deep Linking` | `` |
### `dialog_linking_validator` (`base_src/res/layout/dialog_linking_validator.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Spinner` | `linkingValidatorDropdownMenu` | `` | `visible` |
| `EditText` | `linkingValidatorEditText` | `Enter a value` | `invisible` |
| `Button` | `linkingValidatorButton` | `Next` | `` |
| `EditText` | `keyEditText` | `key` | `` |
| `EditText` | `valueEditText` | `value` | `` |
### `dialog_message` (`base_src/res/layout/dialog_message.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_msg` | `@string/please_type_your_complaint_here` | `` |
### `dialog_move_expense` (`base_src/res/layout/dialog_move_expense.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `editText` | `Enter New Category` | `` |
| `Button` | `cancel` | `@string/btn_cancel` | `` |
| `Button` | `btn_move` | `@string/move` | `` |
### `dialog_payment` (`base_src/res/layout/dialog_payment.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `pd_et_paid_amt` | `` | `` |
| `EditText` | `pd_et_disc_amt` | `` | `` |
| `Spinner` | `sp_payment_mode` | `` | `` |
### `dialog_permission` (`base_src/res/layout/dialog_permission.xml`)
_No interactive widgets or includes_
### `dialog_pick_image` (`base_src/res/layout/dialog_pick_image.xml`)
_No interactive widgets or includes_
### `dialog_recycler_item` (`base_src/res/layout/dialog_recycler_item.xml`)
_No interactive widgets or includes_
### `dialog_renew_now` (`base_src/res/layout/dialog_renew_now.xml`)
_No interactive widgets or includes_
### `dialog_role` (`base_src/res/layout/dialog_role.xml`)
_No interactive widgets or includes_
### `dialog_status` (`base_src/res/layout/dialog_status.xml`)
_No interactive widgets or includes_
### `dialog_user_holidaypopup` (`base_src/res/layout/dialog_user_holidaypopup.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_product_list_dialog` | `` | `` |
| `Button` | `btn_cancel` | `@string/cancel` | `gone` |
| `Button` | `btn_save` | `@string/confirms` | `` |
### `document_item` (`base_src/res/layout/document_item.xml`)
_No interactive widgets or includes_
### `download_item` (`base_src/res/layout/download_item.xml`)
_No interactive widgets or includes_
### `dp_example` (`base_src/res/layout/dp_example.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `give_us_a_review_landmine_button` | `Rate` | `visible` |
### `drawer_item` (`base_src/res/layout/drawer_item.xml`)
_No interactive widgets or includes_
### `each_mode` (`base_src/res/layout/each_mode.xml`)
- **Includes**: `paid_discount_total`
### `fcm_small` (`base_src/res/layout/fcm_small.xml`)
_No interactive widgets or includes_
### `filter_item` (`base_src/res/layout/filter_item.xml`)
_No interactive widgets or includes_
### `fingerprint_dialog_layout` (`base_src/res/layout/fingerprint_dialog_layout.xml`)
_No interactive widgets or includes_
### `footer_layout` (`base_src/res/layout/footer_layout.xml`)
_No interactive widgets or includes_
### `fragment_account` (`base_src/res/layout/fragment_account.xml`)
- **Includes**: `account_refer_layout`, `list_item_account`
### `fragment_add_on_bill` (`base_src/res/layout/fragment_add_on_bill.xml`)
- **Includes**: `partial_cancel_save`, `partial_item_display`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_item` | `@string/items` | `` |
| `EditText` | `et_txtAmount` | `0` | `` |
### `fragment_adjust_balance_display` (`base_src/res/layout/fragment_adjust_balance_display.xml`)
- **Includes**: `partial_horizontal_black_line`, `partial_icon`, `partial_product_main_subtotal`, `partial_product_subtotal`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `bdf_btn_edit_bill` | `@string/edit_bill` | `` |
| `Button` | `bdf_btn_generate` | `@string/generate_bill` | `` |
### `fragment_adjust_bill_balance_display` (`base_src/res/layout/fragment_adjust_bill_balance_display.xml`)
- **Includes**: `partial_icon`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Spinner` | `spn_card_stb` | `` | `` |
| `RecyclerView` | `lv_bill` | `` | `visible` |
| `Button` | `bdf_btn_edit_bill` | `@string/edit_bill` | `` |
| `Button` | `bdf_btn_generate` | `@string/generate_bill` | `` |
| `Button` | `bdf_btn_generate_collectPay` | `@string/generateBillandCollectPayment` | `gone` |
### `fragment_agent_customer_detail` (`base_src/res/layout/fragment_agent_customer_detail.xml`)
- **Includes**: `partial_horizontal_line`, `partial_icon`, `partial_vertical_line`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `fcd_bt_record_payment` | `@string/record_payment` | `` |
| `Button` | `btn_balanceSheet` | `@string/balance_sheet` | `` |
| `Button` | `btn_generatebill` | `@string/calculate_balance` | `` |
### `fragment_agent_customer_list` (`base_src/res/layout/fragment_agent_customer_list.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `search_list` | `` | `gone` |
| `RecyclerView` | `filter` | `` | `` |
### `fragment_agent_subscription_display` (`base_src/res/layout/fragment_agent_subscription_display.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `FloatingActionButton` | `sfd_add_subs` | `` | `gone` |
### `fragment_balance_adjust` (`base_src/res/layout/fragment_balance_adjust.xml`)
- **Includes**: `partial_cancel_save`, `partial_item_display`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_new_balance` | `` | `` |
| `EditText` | `et_change_reason` | `@string/enter_reason_of_change` | `` |
### `fragment_balance_stats_area_wise` (`base_src/res/layout/fragment_balance_stats_area_wise.xml`)
_No interactive widgets or includes_
### `fragment_bill_cable` (`base_src/res/layout/fragment_bill_cable.xml`)
- **Includes**: `partial_icon`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Spinner` | `spn_card_stb` | `` | `` |
| `RecyclerView` | `lv_bill` | `` | `visible` |
| `Button` | `bdf_btn_edit_bill` | `@string/edit_bill` | `` |
| `Button` | `bdf_btn_generate` | `@string/generate_bill` | `` |
| `Button` | `bdf_btn_generate_collectPay` | `Generate Bill and Collect Payment` | `gone` |
### `fragment_ca_cable_customer_detail` (`base_src/res/layout/fragment_ca_cable_customer_detail.xml`)
- **Includes**: `partial_horizontal_line`, `partial_icon`, `partial_vertical_line`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `fcd_bt_record_payment` | `@string/record_payment` | `` |
| `RecyclerView` | `rcv_setupboxNumber` | `` | `` |
| `RecyclerView` | `rcv_cardNumber` | `` | `` |
| `RecyclerView` | `rcv_membershipNumber` | `` | `` |
| `Button` | `btn_balanceSheet` | `@string/balance_sheet` | `` |
| `Button` | `btn_generatebill` | `@string/calculate_balance` | `` |
### `fragment_cable_account` (`base_src/res/layout/fragment_cable_account.xml`)
- **Includes**: `account_refer_layout`, `list_item_account`
### `fragment_cable_customer_detail` (`base_src/res/layout/fragment_cable_customer_detail.xml`)
- **Includes**: `partial_horizontal_line`, `partial_icon`, `partial_vertical_line`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `fcd_bt_record_payment` | `@string/record_payment` | `` |
| `RecyclerView` | `rcv_setupboxNumber` | `` | `` |
| `RecyclerView` | `rcv_cardNumber` | `` | `` |
| `RecyclerView` | `rcv_membershipNumber` | `` | `` |
### `fragment_cable_plan_additional_rate` (`base_src/res/layout/fragment_cable_plan_additional_rate.xml`)
_No interactive widgets or includes_
### `fragment_cable_plan_expand_list` (`base_src/res/layout/fragment_cable_plan_expand_list.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `filter` | `` | `` |
| `EditText` | `et_searchBouquets` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rv_bouquet` | `` | `` |
| `EditText` | `et_searchPackage` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rv_package` | `` | `` |
| `EditText` | `et_searchbasepack` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rv_basepack` | `` | `` |
| `EditText` | `et_searchPaid` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rv_payedChannels` | `` | `` |
| `EditText` | `et_searchFree` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rv_free_channels` | `` | `` |
| `EditText` | `et_searchAll` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rv_all` | `` | `` |
### `fragment_cable_plan_list` (`base_src/res/layout/fragment_cable_plan_list.xml`)
_No interactive widgets or includes_
### `fragment_cable_plan_rate_display` (`base_src/res/layout/fragment_cable_plan_rate_display.xml`)
_No interactive widgets or includes_
### `fragment_cable_subscription_display` (`base_src/res/layout/fragment_cable_subscription_display.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `FloatingActionButton` | `sfd_add_subs` | `` | `` |
### `fragment_channel_request` (`base_src/res/layout/fragment_channel_request.xml`)
_No interactive widgets or includes_
### `fragment_complaint_box` (`base_src/res/layout/fragment_complaint_box.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_complaint` | `` | `` |
| `EditText` | `et_searchSection` | `@string/please_type_for_search` | `visible` |
### `fragment_complete_profile` (`base_src/res/layout/fragment_complete_profile.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `tv_agency_name` | `` | `` |
| `EditText` | `et_password` | `@string/createYourPassword` | `` |
| `CheckBox` | `cb_select_all` | `` | `` |
### `fragment_customer_detail` (`base_src/res/layout/fragment_customer_detail.xml`)
- **Includes**: `partial_horizontal_line`, `partial_icon`, `partial_vertical_line`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `fcd_bt_record_payment` | `@string/record_payment` | `` |
### `fragment_customer_extra_rate` (`base_src/res/layout/fragment_customer_extra_rate.xml`)
_No interactive widgets or includes_
### `fragment_customer_list` (`base_src/res/layout/fragment_customer_list.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `search_list` | `` | `gone` |
| `RecyclerView` | `filter` | `` | `` |
### `fragment_customer_status` (`base_src/res/layout/fragment_customer_status.xml`)
_No interactive widgets or includes_
### `fragment_daily_fix_amount` (`base_src/res/layout/fragment_daily_fix_amount.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_searchSection` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rc_products` | `` | `` |
| `CheckBox` | `chk_default` | `@string/set_default` | `gone` |
| `Button` | `bt_continue` | `@string/save` | `` |
### `fragment_detail_customer` (`base_src/res/layout/fragment_detail_customer.xml`)
- **Includes**: `partial_icon`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `sdf_lv_subscription` | `` | `visible` |
| `RecyclerView` | `rcv_setupboxNumber` | `` | `visible` |
| `RecyclerView` | `rcv_document` | `` | `visible` |
| `SwitchCompat` | `sc_holidayActive` | `` | `` |
| `SwitchCompat` | `sc_billingonoff` | `` | `` |
| `SwitchCompat` | `sw_billing` | `` | `gone` |
| `BottomNavigationView` | `navigation` | `` | `` |
### `fragment_english` (`base_src/res/layout/fragment_english.xml`)
_No interactive widgets or includes_
### `fragment_enter_mobile` (`base_src/res/layout/fragment_enter_mobile.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_mobile_no` | `@string/enter_mobile` | `` |
| `Button` | `bt_next` | `@string/next_step` | `gone` |
| `EditText` | `et_password` | `**********` | `` |
| `Button` | `bt_login` | `@string/login_label` | `` |
| `Button` | `bt_generate_otp` | `@string/genrate_otp` | `` |
### `fragment_expand_plan_amount` (`base_src/res/layout/fragment_expand_plan_amount.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `filter` | `` | `` |
| `EditText` | `et_searchSection` | `@string/please_type_for_search` | `gone` |
| `EditText` | `et_searchBouquets` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rv_bouquet` | `` | `` |
| `EditText` | `et_searchPackage` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rv_package` | `` | `` |
| `EditText` | `et_searchbasepack` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rv_basepack` | `` | `` |
| `EditText` | `et_searchPaid` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rv_payedChannels` | `` | `` |
| `EditText` | `et_searchFree` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rv_free_channels` | `` | `` |
| `EditText` | `et_searchAll` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rv_all` | `` | `` |
| `EditText` | `et_searchActive` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rv_active` | `` | `` |
### `fragment_expense` (`base_src/res/layout/fragment_expense.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `filter` | `` | `` |
### `fragment_fix_amount` (`base_src/res/layout/fragment_fix_amount.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_amount` | `@string/enter_amount_per_month` | `` |
| `Button` | `bt_continue` | `@string/save` | `` |
### `fragment_hindi` (`base_src/res/layout/fragment_hindi.xml`)
_No interactive widgets or includes_
### `fragment_homepage` (`base_src/res/layout/fragment_homepage.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `TabLayout` | `tabs` | `` | `` |
| `FloatingActionButton` | `fab_cust` | `` | `` |
### `fragment_internet_check` (`base_src/res/layout/fragment_internet_check.xml`)
_No interactive widgets or includes_
### `fragment_language_change` (`base_src/res/layout/fragment_language_change.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RadioGroup` | `rg_pick_language` | `` | `` |
| `RadioButton` | `rb_english` | `@string/english` | `` |
| `RadioButton` | `rb_hindi` | `@string/hindi` | `` |
| `RadioButton` | `rb_kannada` | `@string/kannada` | `visible` |
| `RadioButton` | `rb_malayalam` | `@string/malayalam` | `gone` |
| `RadioButton` | `rb_marathi` | `@string/marathi` | `` |
| `RadioButton` | `rb_telugu` | `@string/telugu` | `` |
| `RadioButton` | `rb_tamil` | `@string/tamil` | `` |
| `RadioButton` | `rb_bengali` | `@string/bengali` | `` |
| `RadioButton` | `rb_gujrati` | `@string/gujrati` | `` |
| `Button` | `btn_apply` | `@string/apply` | `gone` |
### `fragment_main_customer` (`base_src/res/layout/fragment_main_customer.xml`)
- **Includes**: `partial_horizontal_line`
### `fragment_main_rect` (`base_src/res/layout/fragment_main_rect.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `tv_numberValue` | `Enter your document name` | `` |
| `Button` | `Cancel` | `@string/cancel` | `` |
| `Button` | `tv_select_count` | `@string/rotate` | `visible` |
| `Button` | `send` | `@string/done` | `` |
### `fragment_new_profile` (`base_src/res/layout/fragment_new_profile.xml`)
- **Includes**: `partial_cancel_save`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `pf_tv_agency_name` | `@string/business_name_label` | `` |
| `EditText` | `pf_tv_address_name` | `@string/address` | `` |
| `EditText` | `pf_tv_country_name` | `@string/country` | `` |
| `EditText` | `pf_tv_state_name` | `@string/label_state` | `` |
| `EditText` | `pf_tv_city_name` | `@string/label_city` | `` |
| `EditText` | `pf_tv_mso_name` | `@string/mSOList` | `` |
| `EditText` | `pf_tv_gst_name` | `@string/gst_number` | `` |
| `RadioGroup` | `rg_no_automatic` | `` | `` |
| `RadioButton` | `rb_noAutomatic` | `@string/no_automatic_billing` | `` |
| `RadioButton` | `rb_daily` | `@string/daily_automatic_billing` | `` |
| `RadioButton` | `rb_monthend` | `@string/month_end_automatic` | `` |
| `RadioGroup` | `rg_gstType` | `` | `` |
| `RadioButton` | `rb_noGST` | `@string/label_no_gst` | `` |
| `RadioButton` | `rb_CSGST` | `@string/cgst_sgst_des_rb` | `` |
| `RadioButton` | `rb_IGST` | `@string/igst_des_rb` | `` |
| `RadioGroup` | `rg_type` | `` | `` |
| `RadioButton` | `rb_post` | `@string/postpaid` | `` |
| `RadioButton` | `rb_pre` | `@string/prepaid` | `` |
| `CheckBox` | `chk_generate` | `@string/generate_bill_save` | `gone` |
| `RadioButton` | `rb_monthly` | `@string/every_month` | `` |
| `RadioButton` | `rb_custom` | `@string/every` | `` |
| `EditText` | `et_days` | `30` | `` |
| `RadioButton` | `rb_mmth_to_mnth` | `@string/every` | `` |
| `EditText` | `et_months` | `1` | `` |
| `EditText` | `et_pref_mobile` | `` | `` |
| `EditText` | `et_pref_name` | `` | `` |
| `SwitchCompat` | `switch_auto_reminder` | `@string/send_monthly_bill_reminder_to_customer` | `` |
| `EditText` | `pf_et_reminderNoOfDays` | `` | `visible` |
| `EditText` | `et_sig_text` | `@string/msg` | `` |
| `SwitchCompat` | `aswitch` | `` | `` |
### `fragment_news_paper_magazine_list` (`base_src/res/layout/fragment_news_paper_magazine_list.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btn_cancel` | `@string/cancel` | `` |
| `Button` | `btn_update` | `@string/next_step` | `` |
### `fragment_notification` (`base_src/res/layout/fragment_notification.xml`)
_No interactive widgets or includes_
### `fragment_payment_summary` (`base_src/res/layout/fragment_payment_summary.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btn_from_date` | `` | `` |
| `Button` | `btn_to_date` | `` | `` |
| `Button` | `fcd_bt_record_payment` | `@string/get_summary` | `` |
### `fragment_payment_summary_display` (`base_src/res/layout/fragment_payment_summary_display.xml`)
- **Includes**: `paid_discount_total`, `partial_horizontal_line`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_modes_final` | `` | `visible` |
| `RecyclerView` | `rv_modes` | `` | `` |
### `fragment_plan_amount` (`base_src/res/layout/fragment_plan_amount.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_searchSection` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `rc_products` | `` | `visible` |
| `Button` | `bt_continue` | `@string/save` | `` |
### `fragment_product_detail` (`base_src/res/layout/fragment_product_detail.xml`)
- **Includes**: `partial_icon`
### `fragment_product_extra_rate` (`base_src/res/layout/fragment_product_extra_rate.xml`)
_No interactive widgets or includes_
### `fragment_product_list` (`base_src/res/layout/fragment_product_list.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `filter` | `` | `` |
### `fragment_product_rate_display` (`base_src/res/layout/fragment_product_rate_display.xml`)
_No interactive widgets or includes_
### `fragment_product_status` (`base_src/res/layout/fragment_product_status.xml`)
_No interactive widgets or includes_
### `fragment_ren_this_today` (`base_src/res/layout/fragment_ren_this_today.xml`)
- **Includes**: `layout_empty_view`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `AppCompatButton` | `btn_renew` | `@string/label_renew` | `gone` |
### `fragment_report` (`base_src/res/layout/fragment_report.xml`)
_No interactive widgets or includes_
### `fragment_select_role` (`base_src/res/layout/fragment_select_role.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_roles` | `` | `` |
| `Button` | `bt_role_next` | `@string/next_step` | `gone` |
### `fragment_shop_customer_transaction` (`base_src/res/layout/fragment_shop_customer_transaction.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `searchView` | `@string/search` | `` |
| `RecyclerView` | `rv_transaction` | `` | `` |
### `fragment_shopkeeper_profile` (`base_src/res/layout/fragment_shopkeeper_profile.xml`)
- **Includes**: `partial_cancel_save`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `pf_tv_agency_name` | `` | `` |
| `EditText` | `pf_tv_paytm_no` | `` | `gone` |
| `EditText` | `pf_tv_bhim_no` | `` | `gone` |
| `SwitchCompat` | `switch_auto_msg` | `` | `` |
| `SwitchCompat` | `switch_export_contact` | `` | `` |
| `EditText` | `et_sig_text` | `@string/enter_your_account_details_here` | `` |
| `SwitchCompat` | `aswitch` | `` | `` |
### `fragment_sp_customer_list` (`base_src/res/layout/fragment_sp_customer_list.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `filter` | `` | `` |
| `EditText` | `et_searchSection` | `@string/please_type_for_search` | `` |
| `RecyclerView` | `recycler_shopCustomerList` | `` | `visible` |
### `fragment_subscription_display` (`base_src/res/layout/fragment_subscription_display.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `FloatingActionButton` | `sfd_add_subs` | `` | `` |
### `fragment_suite` (`base_src/res/layout/fragment_suite.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `recycleviewSuite` | `` | `` |
### `fragment_summary` (`base_src/res/layout/fragment_summary.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `iv_sync` | `@string/syncNow` | `visible` |
| `RecyclerView` | `recycler_summary` | `` | `` |
### `fragment_summary_balance_stats` (`base_src/res/layout/fragment_summary_balance_stats.xml`)
- **Includes**: `partial_balance_stats`, `partial_horizontal_black_line`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btn_get_area_balance` | `@string/area_wise_stats` | `` |
### `fragment_summary_detail` (`base_src/res/layout/fragment_summary_detail.xml`)
- **Includes**: `layout_empty_view`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_plan` | `` | `` |
| `RecyclerView` | `rv_dates` | `` | `gone` |
### `fragment_sync_status` (`base_src/res/layout/fragment_sync_status.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `iv_sync` | `@string/syncNow` | `visible` |
### `fragment_verify_otp` (`base_src/res/layout/fragment_verify_otp.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `pinview1` | `Ex.123345` | `` |
| `Button` | `` | `verify` | `` |
### `fragment_water_account` (`base_src/res/layout/fragment_water_account.xml`)
- **Includes**: `account_refer_layout`, `list_item_account`
### `fragment_water_customer_detail` (`base_src/res/layout/fragment_water_customer_detail.xml`)
- **Includes**: `partial_horizontal_line`, `partial_icon`, `partial_vertical_line`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `fcd_bt_record_payment` | `@string/record_payment` | `` |
### `fragment_water_plan_additional_rate` (`base_src/res/layout/fragment_water_plan_additional_rate.xml`)
_No interactive widgets or includes_
### `fragment_water_plan_rate_display` (`base_src/res/layout/fragment_water_plan_rate_display.xml`)
_No interactive widgets or includes_
### `fragment_water_product_rate_display` (`base_src/res/layout/fragment_water_product_rate_display.xml`)
_No interactive widgets or includes_
### `fragment_water_subscripton_display` (`base_src/res/layout/fragment_water_subscripton_display.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `FloatingActionButton` | `sfd_add_subs` | `` | `` |
### `header_view_modes` (`base_src/res/layout/header_view_modes.xml`)
_No interactive widgets or includes_
### `how_to_use_view` (`base_src/res/layout/how_to_use_view.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `TabLayout` | `tab_layout1` | `` | `` |
### `image` (`base_src/res/layout/image.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `collapse_button` | `` | `` |
### `indicator_layout` (`base_src/res/layout/indicator_layout.xml`)
_No interactive widgets or includes_
### `integration_validator_dialog_row_item` (`base_src/res/layout/integration_validator_dialog_row_item.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `details_button` | `Details` | `` |
### `item_areawise_customer_subscription` (`base_src/res/layout/item_areawise_customer_subscription.xml`)
_No interactive widgets or includes_
### `item_areawise_subscription` (`base_src/res/layout/item_areawise_subscription.xml`)
_No interactive widgets or includes_
### `item_balancesheet_adjust` (`base_src/res/layout/item_balancesheet_adjust.xml`)
_No interactive widgets or includes_
### `item_balancesheet_bill` (`base_src/res/layout/item_balancesheet_bill.xml`)
_No interactive widgets or includes_
### `item_balancesheet_payment` (`base_src/res/layout/item_balancesheet_payment.xml`)
_No interactive widgets or includes_
### `item_bill_cable` (`base_src/res/layout/item_bill_cable.xml`)
_No interactive widgets or includes_
### `item_cable_display_number` (`base_src/res/layout/item_cable_display_number.xml`)
_No interactive widgets or includes_
### `item_cable_number` (`base_src/res/layout/item_cable_number.xml`)
_No interactive widgets or includes_
### `item_cart` (`base_src/res/layout/item_cart.xml`)
_No interactive widgets or includes_
### `item_category` (`base_src/res/layout/item_category.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `AppCompatCheckBox` | `checkboxItem` | `` | `visible` |
### `item_comment` (`base_src/res/layout/item_comment.xml`)
_No interactive widgets or includes_
### `item_complaint` (`base_src/res/layout/item_complaint.xml`)
_No interactive widgets or includes_
### `item_customer_product` (`base_src/res/layout/item_customer_product.xml`)
_No interactive widgets or includes_
### `item_customer_summary` (`base_src/res/layout/item_customer_summary.xml`)
_No interactive widgets or includes_
### `item_date_sale` (`base_src/res/layout/item_date_sale.xml`)
_No interactive widgets or includes_
### `item_datesale_main` (`base_src/res/layout/item_datesale_main.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_customer` | `` | `gone` |
### `item_day` (`base_src/res/layout/item_day.xml`)
_No interactive widgets or includes_
### `item_deleted_customer` (`base_src/res/layout/item_deleted_customer.xml`)
_No interactive widgets or includes_
### `item_delivery_data` (`base_src/res/layout/item_delivery_data.xml`)
_No interactive widgets or includes_
### `item_docu_new` (`base_src/res/layout/item_docu_new.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `tv_numberValue` | `Enter your document name` | `` |
### `item_document` (`base_src/res/layout/item_document.xml`)
_No interactive widgets or includes_
### `item_edit_bill` (`base_src/res/layout/item_edit_bill.xml`)
_No interactive widgets or includes_
### `item_expense` (`base_src/res/layout/item_expense.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `CheckBox` | `checkbox` | `` | `gone` |
### `item_hardware_detail` (`base_src/res/layout/item_hardware_detail.xml`)
_No interactive widgets or includes_
### `item_header` (`base_src/res/layout/item_header.xml`)
_No interactive widgets or includes_
### `item_layout` (`base_src/res/layout/item_layout.xml`)
_No interactive widgets or includes_
### `item_office_time` (`base_src/res/layout/item_office_time.xml`)
_No interactive widgets or includes_
### `item_office_time_edit` (`base_src/res/layout/item_office_time_edit.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `SwitchCompat` | `switch_status` | `` | `` |
### `item_payment_modes` (`base_src/res/layout/item_payment_modes.xml`)
- **Includes**: `paid_discount_total`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_modes` | `` | `` |
### `item_plan_cable` (`base_src/res/layout/item_plan_cable.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `tv_quantity` | `0` | `` |
### `item_premium_plan` (`base_src/res/layout/item_premium_plan.xml`)
_No interactive widgets or includes_
### `item_profile_options` (`base_src/res/layout/item_profile_options.xml`)
_No interactive widgets or includes_
### `item_role` (`base_src/res/layout/item_role.xml`)
_No interactive widgets or includes_
### `item_sale_main` (`base_src/res/layout/item_sale_main.xml`)
_No interactive widgets or includes_
### `item_shop_customer_list` (`base_src/res/layout/item_shop_customer_list.xml`)
_No interactive widgets or includes_
### `item_subscribed` (`base_src/res/layout/item_subscribed.xml`)
_No interactive widgets or includes_
### `item_suite` (`base_src/res/layout/item_suite.xml`)
_No interactive widgets or includes_
### `item_summary` (`base_src/res/layout/item_summary.xml`)
_No interactive widgets or includes_
### `item_veiled_layout` (`base_src/res/layout/item_veiled_layout.xml`)
_No interactive widgets or includes_
### `item_view_complaint` (`base_src/res/layout/item_view_complaint.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Spinner` | `spn_agents` | `` | `` |
### `layout` (`base_src/res/layout/layout.xml`)
_No interactive widgets or includes_
### `layout_empty_view` (`base_src/res/layout/layout_empty_view.xml`)
_No interactive widgets or includes_
### `linking_validator_dialog_row_item` (`base_src/res/layout/linking_validator_dialog_row_item.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `linkingValidatorRowInfoButton` | `Info` | `` |
| `Button` | `linkingValidatorRowActionButton` | `Share` | `` |
| `Button` | `linkingValidatorRowDebugButton` | `Debug` | `` |
### `list_group_item` (`base_src/res/layout/list_group_item.xml`)
_No interactive widgets or includes_
### `list_item_account` (`base_src/res/layout/list_item_account.xml`)
_No interactive widgets or includes_
### `list_item_balance` (`base_src/res/layout/list_item_balance.xml`)
_No interactive widgets or includes_
### `list_item_balance_stats` (`base_src/res/layout/list_item_balance_stats.xml`)
- **Includes**: `partial_balance_stats`, `partial_horizontal_black_line`
### `list_item_check_product_cable` (`base_src/res/layout/list_item_check_product_cable.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_qty` | `` | `` |
### `list_item_customer` (`base_src/res/layout/list_item_customer.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `SwitchCompat` | `attendenceSwitch` | `` | `gone` |
| `CheckBox` | `checkbox` | `` | `gone` |
| `RadioButton` | `radio` | `` | `gone` |
### `list_item_existing_role` (`base_src/res/layout/list_item_existing_role.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `SwitchCompat` | `attendenceSwitch` | `` | `gone` |
| `CheckBox` | `checkbox` | `` | `gone` |
### `list_item_header_expandable_group` (`base_src/res/layout/list_item_header_expandable_group.xml`)
_No interactive widgets or includes_
### `list_item_header_group` (`base_src/res/layout/list_item_header_group.xml`)
_No interactive widgets or includes_
### `list_item_header_subscription` (`base_src/res/layout/list_item_header_subscription.xml`)
_No interactive widgets or includes_
### `list_item_more_expense` (`base_src/res/layout/list_item_more_expense.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RadioButton` | `radiobutton` | `` | `visible` |
### `list_item_new_customer` (`base_src/res/layout/list_item_new_customer.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `SwitchCompat` | `attendenceSwitch` | `` | `gone` |
### `list_item_notification` (`base_src/res/layout/list_item_notification.xml`)
_No interactive widgets or includes_
### `list_item_payment_summary` (`base_src/res/layout/list_item_payment_summary.xml`)
_No interactive widgets or includes_
### `list_item_product` (`base_src/res/layout/list_item_product.xml`)
_No interactive widgets or includes_
### `list_item_product1` (`base_src/res/layout/list_item_product1.xml`)
_No interactive widgets or includes_
### `list_item_product_cable` (`base_src/res/layout/list_item_product_cable.xml`)
_No interactive widgets or includes_
### `list_item_product_rate` (`base_src/res/layout/list_item_product_rate.xml`)
_No interactive widgets or includes_
### `list_item_product_subtotal` (`base_src/res/layout/list_item_product_subtotal.xml`)
_No interactive widgets or includes_
### `list_item_shop_balance` (`base_src/res/layout/list_item_shop_balance.xml`)
_No interactive widgets or includes_
### `list_item_subscription` (`base_src/res/layout/list_item_subscription.xml`)
_No interactive widgets or includes_
### `list_item_subscription_add` (`base_src/res/layout/list_item_subscription_add.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btnSubAdd` | `@string/add` | `visible` |
| `EditText` | `productShow` | `0` | `` |
### `listview_filter_checkbox` (`base_src/res/layout/listview_filter_checkbox.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `CheckBox` | `checkBox1` | `@string/no_billing_area` | `` |
### `m3_alert_dialog` (`base_src/res/layout/m3_alert_dialog.xml`)
- **Includes**: `m3_alert_dialog_actions`, `m3_alert_dialog_title`
### `m3_alert_dialog_actions` (`base_src/res/layout/m3_alert_dialog_actions.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `button3` | `` | `` |
| `Button` | `button2` | `` | `` |
| `Button` | `button1` | `` | `` |
### `m3_alert_dialog_title` (`base_src/res/layout/m3_alert_dialog_title.xml`)
_No interactive widgets or includes_
### `m3_auto_complete_simple_item` (`base_src/res/layout/m3_auto_complete_simple_item.xml`)
_No interactive widgets or includes_
### `m3_side_sheet_dialog` (`base_src/res/layout/m3_side_sheet_dialog.xml`)
_No interactive widgets or includes_
### `main_screen_popup` (`base_src/res/layout/main_screen_popup.xml`)
_No interactive widgets or includes_
### `material_chip_input_combo` (`base_src/res/layout/material_chip_input_combo.xml`)
_No interactive widgets or includes_
### `material_clock_display` (`base_src/res/layout/material_clock_display.xml`)
- **Includes**: `material_clock_display_divider`, `material_time_chip`
### `material_clock_display_divider` (`base_src/res/layout/material_clock_display_divider.xml`)
_No interactive widgets or includes_
### `material_clock_period_toggle` (`base_src/res/layout/material_clock_period_toggle.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `MaterialButton` | `material_clock_period_am_button` | `@string/material_timepicker_am` | `` |
| `MaterialButton` | `material_clock_period_pm_button` | `@string/material_timepicker_pm` | `` |
### `material_clockface_textview` (`base_src/res/layout/material_clockface_textview.xml`)
_No interactive widgets or includes_
### `material_clockface_view` (`base_src/res/layout/material_clockface_view.xml`)
_No interactive widgets or includes_
### `material_radial_view_group` (`base_src/res/layout/material_radial_view_group.xml`)
_No interactive widgets or includes_
### `material_textinput_timepicker` (`base_src/res/layout/material_textinput_timepicker.xml`)
- **Includes**: `material_clock_period_toggle`, `material_timepicker_textinput_display`
### `material_time_chip` (`base_src/res/layout/material_time_chip.xml`)
_No interactive widgets or includes_
### `material_time_input` (`base_src/res/layout/material_time_input.xml`)
_No interactive widgets or includes_
### `material_timepicker` (`base_src/res/layout/material_timepicker.xml`)
- **Includes**: `material_clock_display`, `material_clock_period_toggle`
### `material_timepicker_dialog` (`base_src/res/layout/material_timepicker_dialog.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `MaterialButton` | `material_timepicker_mode_button` | `` | `` |
| `Button` | `material_timepicker_cancel_button` | `@string/mtrl_timepicker_cancel` | `` |
| `Button` | `material_timepicker_ok_button` | `@string/mtrl_timepicker_confirm` | `` |
### `material_timepicker_textinput_display` (`base_src/res/layout/material_timepicker_textinput_display.xml`)
- **Includes**: `material_chip_input_combo`, `material_clock_display_divider`
### `menu_badge_item` (`base_src/res/layout/menu_badge_item.xml`)
_No interactive widgets or includes_
### `modal` (`base_src/res/layout/modal.xml`)
- **Includes**: `modal_portrait_inner`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `collapse_button` | `` | `` |
### `modal_portrait_inner` (`base_src/res/layout/modal_portrait_inner.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `button` | `` | `` |
### `month` (`base_src/res/layout/month.xml`)
- **Includes**: `week`
### `mtrl_alert_dialog` (`base_src/res/layout/mtrl_alert_dialog.xml`)
- **Includes**: `mtrl_alert_dialog_actions`, `mtrl_alert_dialog_title`
### `mtrl_alert_dialog_actions` (`base_src/res/layout/mtrl_alert_dialog_actions.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `button3` | `` | `` |
| `Button` | `button2` | `` | `` |
| `Button` | `button1` | `` | `` |
### `mtrl_alert_dialog_title` (`base_src/res/layout/mtrl_alert_dialog_title.xml`)
_No interactive widgets or includes_
### `mtrl_alert_select_dialog_item` (`base_src/res/layout/mtrl_alert_select_dialog_item.xml`)
_No interactive widgets or includes_
### `mtrl_alert_select_dialog_multichoice` (`base_src/res/layout/mtrl_alert_select_dialog_multichoice.xml`)
_No interactive widgets or includes_
### `mtrl_alert_select_dialog_singlechoice` (`base_src/res/layout/mtrl_alert_select_dialog_singlechoice.xml`)
_No interactive widgets or includes_
### `mtrl_auto_complete_simple_item` (`base_src/res/layout/mtrl_auto_complete_simple_item.xml`)
_No interactive widgets or includes_
### `mtrl_calendar_day` (`base_src/res/layout/mtrl_calendar_day.xml`)
_No interactive widgets or includes_
### `mtrl_calendar_day_of_week` (`base_src/res/layout/mtrl_calendar_day_of_week.xml`)
_No interactive widgets or includes_
### `mtrl_calendar_days_of_week` (`base_src/res/layout/mtrl_calendar_days_of_week.xml`)
_No interactive widgets or includes_
### `mtrl_calendar_horizontal` (`base_src/res/layout/mtrl_calendar_horizontal.xml`)
- **Includes**: `mtrl_calendar_days_of_week`, `mtrl_calendar_month_navigation`, `mtrl_calendar_months`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `mtrl_calendar_year_selector_frame` | `` | `` |
### `mtrl_calendar_month` (`base_src/res/layout/mtrl_calendar_month.xml`)
_No interactive widgets or includes_
### `mtrl_calendar_month_labeled` (`base_src/res/layout/mtrl_calendar_month_labeled.xml`)
- **Includes**: `mtrl_calendar_month`
### `mtrl_calendar_month_navigation` (`base_src/res/layout/mtrl_calendar_month_navigation.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `MaterialButton` | `month_navigation_fragment_toggle` | `` | `` |
| `MaterialButton` | `month_navigation_previous` | `` | `` |
| `MaterialButton` | `month_navigation_next` | `` | `` |
### `mtrl_calendar_months` (`base_src/res/layout/mtrl_calendar_months.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `mtrl_calendar_months` | `` | `` |
### `mtrl_calendar_vertical` (`base_src/res/layout/mtrl_calendar_vertical.xml`)
- **Includes**: `mtrl_calendar_days_of_week`, `mtrl_calendar_months`
### `mtrl_calendar_year` (`base_src/res/layout/mtrl_calendar_year.xml`)
_No interactive widgets or includes_
### `mtrl_layout_snackbar` (`base_src/res/layout/mtrl_layout_snackbar.xml`)
_No interactive widgets or includes_
### `mtrl_layout_snackbar_include` (`base_src/res/layout/mtrl_layout_snackbar_include.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `snackbar_action` | `` | `gone` |
### `mtrl_navigation_rail_item` (`base_src/res/layout/mtrl_navigation_rail_item.xml`)
_No interactive widgets or includes_
### `mtrl_picker_actions` (`base_src/res/layout/mtrl_picker_actions.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `cancel_button` | `@string/mtrl_picker_cancel` | `` |
| `Button` | `confirm_button` | `@string/mtrl_picker_confirm` | `` |
### `mtrl_picker_dialog` (`base_src/res/layout/mtrl_picker_dialog.xml`)
- **Includes**: `mtrl_picker_actions`, `mtrl_picker_header_dialog`
### `mtrl_picker_fullscreen` (`base_src/res/layout/mtrl_picker_fullscreen.xml`)
- **Includes**: `mtrl_picker_header_fullscreen`
### `mtrl_picker_header_dialog` (`base_src/res/layout/mtrl_picker_header_dialog.xml`)
- **Includes**: `mtrl_picker_header_selection_text`, `mtrl_picker_header_title_text`, `mtrl_picker_header_toggle`
### `mtrl_picker_header_fullscreen` (`base_src/res/layout/mtrl_picker_header_fullscreen.xml`)
- **Includes**: `mtrl_picker_header_toggle`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `MaterialButton` | `cancel_button` | `` | `` |
| `MaterialButton` | `confirm_button` | `@string/mtrl_picker_save` | `` |
### `mtrl_picker_header_selection_text` (`base_src/res/layout/mtrl_picker_header_selection_text.xml`)
_No interactive widgets or includes_
### `mtrl_picker_header_title_text` (`base_src/res/layout/mtrl_picker_header_title_text.xml`)
_No interactive widgets or includes_
### `mtrl_picker_header_toggle` (`base_src/res/layout/mtrl_picker_header_toggle.xml`)
_No interactive widgets or includes_
### `mtrl_picker_text_input_date` (`base_src/res/layout/mtrl_picker_text_input_date.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `TextInputEditText` | `` | `@string/mtrl_picker_text_input_date_hint` | `` |
### `mtrl_picker_text_input_date_range` (`base_src/res/layout/mtrl_picker_text_input_date_range.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `TextInputEditText` | `` | `@string/mtrl_picker_text_input_date_range_start_hint` | `` |
| `TextInputEditText` | `` | `@string/mtrl_picker_text_input_date_range_end_hint` | `` |
### `mtrl_search_bar` (`base_src/res/layout/mtrl_search_bar.xml`)
_No interactive widgets or includes_
### `mtrl_search_view` (`base_src/res/layout/mtrl_search_view.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `open_search_view_edit_text` | `` | `` |
### `notification_action` (`base_src/res/layout/notification_action.xml`)
_No interactive widgets or includes_
### `notification_action_tombstone` (`base_src/res/layout/notification_action_tombstone.xml`)
_No interactive widgets or includes_
### `notification_media_action` (`base_src/res/layout/notification_media_action.xml`)
_No interactive widgets or includes_
### `notification_media_cancel_action` (`base_src/res/layout/notification_media_cancel_action.xml`)
_No interactive widgets or includes_
### `notification_template_big_media` (`base_src/res/layout/notification_template_big_media.xml`)
- **Includes**: `notification_media_cancel_action`, `notification_template_icon_group`, `notification_template_lines_media`
### `notification_template_big_media_custom` (`base_src/res/layout/notification_template_big_media_custom.xml`)
- **Includes**: `notification_media_cancel_action`, `notification_template_icon_group`
### `notification_template_big_media_narrow` (`base_src/res/layout/notification_template_big_media_narrow.xml`)
- **Includes**: `notification_media_cancel_action`, `notification_template_lines_media`
### `notification_template_big_media_narrow_custom` (`base_src/res/layout/notification_template_big_media_narrow_custom.xml`)
- **Includes**: `notification_media_cancel_action`
### `notification_template_custom_big` (`base_src/res/layout/notification_template_custom_big.xml`)
- **Includes**: `notification_template_icon_group`
### `notification_template_icon_group` (`base_src/res/layout/notification_template_icon_group.xml`)
_No interactive widgets or includes_
### `notification_template_lines_media` (`base_src/res/layout/notification_template_lines_media.xml`)
_No interactive widgets or includes_
### `notification_template_media` (`base_src/res/layout/notification_template_media.xml`)
- **Includes**: `notification_media_cancel_action`, `notification_template_icon_group`, `notification_template_lines_media`
### `notification_template_media_custom` (`base_src/res/layout/notification_template_media_custom.xml`)
- **Includes**: `notification_media_cancel_action`, `notification_template_icon_group`
### `notification_template_part_chronometer` (`base_src/res/layout/notification_template_part_chronometer.xml`)
_No interactive widgets or includes_
### `notification_template_part_time` (`base_src/res/layout/notification_template_part_time.xml`)
_No interactive widgets or includes_
### `otpview_layout` (`base_src/res/layout/otpview_layout.xml`)
_No interactive widgets or includes_
### `paid_discount_total` (`base_src/res/layout/paid_discount_total.xml`)
_No interactive widgets or includes_
### `partial_balance_stats` (`base_src/res/layout/partial_balance_stats.xml`)
_No interactive widgets or includes_
### `partial_cable_extra_rate` (`base_src/res/layout/partial_cable_extra_rate.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `per_et_del_chrg_mnth` | `0` | `` |
### `partial_cable_plan_desc` (`base_src/res/layout/partial_cable_plan_desc.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_product_name` | `@string/label_plan_name` | `` |
| `EditText` | `et_product_desc` | `@string/product_description` | `` |
| `Spinner` | `sp_language` | `` | `` |
| `Spinner` | `sp_category` | `` | `` |
### `partial_cable_product_rate` (`base_src/res/layout/partial_cable_product_rate.xml`)
- **Includes**: `partial_product_rate_date`, `partial_product_rate_day`, `partial_product_rate_month`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_planRate` | `0` | `` |
| `RadioGroup` | `rg_product_frequency` | `` | `gone` |
| `RadioButton` | `rb_day_wise` | `@string/day_wise` | `` |
| `RadioButton` | `rb_date_wise` | `@string/date_wise` | `` |
| `RadioButton` | `rb_month_wise` | `@string/month_wise` | `` |
### `partial_cancel_save` (`base_src/res/layout/partial_cancel_save.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `AppCompatButton` | `btn_cancel` | `@string/cancel` | `gone` |
| `AppCompatButton` | `btn_save` | `@string/save` | `` |
### `partial_date_display` (`base_src/res/layout/partial_date_display.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btn_date_picker` | `` | `` |
### `partial_date_time_display` (`base_src/res/layout/partial_date_time_display.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btn_date_time_picker` | `` | `` |
### `partial_extra_rate` (`base_src/res/layout/partial_extra_rate.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `per_et_del_chrg_mnth` | `0` | `` |
### `partial_horizontal_black_line` (`base_src/res/layout/partial_horizontal_black_line.xml`)
_No interactive widgets or includes_
### `partial_horizontal_grey_line` (`base_src/res/layout/partial_horizontal_grey_line.xml`)
_No interactive widgets or includes_
### `partial_horizontal_line` (`base_src/res/layout/partial_horizontal_line.xml`)
_No interactive widgets or includes_
### `partial_horizontal_white_line` (`base_src/res/layout/partial_horizontal_white_line.xml`)
_No interactive widgets or includes_
### `partial_icon` (`base_src/res/layout/partial_icon.xml`)
_No interactive widgets or includes_
### `partial_item_display` (`base_src/res/layout/partial_item_display.xml`)
_No interactive widgets or includes_
### `partial_product_desc` (`base_src/res/layout/partial_product_desc.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_product_name` | `@string/product_name` | `` |
| `EditText` | `et_product_desc` | `@string/product_description` | `` |
| `Spinner` | `sp_language` | `` | `` |
| `Spinner` | `sp_category` | `` | `` |
### `partial_product_gst` (`base_src/res/layout/partial_product_gst.xml`)
_No interactive widgets or includes_
### `partial_product_gst_desc` (`base_src/res/layout/partial_product_gst_desc.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_product_name` | `@string/product_name` | `` |
| `EditText` | `et_product_code` | `@string/product_code` | `` |
| `EditText` | `et_hsn_code` | `@string/hsnCode` | `` |
| `EditText` | `et_product_desc` | `@string/product_description` | `` |
| `EditText` | `et_tax_value` | `@string/label_total_tax_percentage` | `gone` |
| `Spinner` | `et_gst_value` | `@string/label_gst_value` | `` |
| `Spinner` | `sp_change` | `` | `` |
| `Spinner` | `sp_genre_value` | `` | `` |
| `Spinner` | `sp_hd_sd_value` | `` | `` |
| `Spinner` | `sp_pay_fta_value` | `` | `` |
| `Spinner` | `sp_language` | `` | `` |
| `Spinner` | `sp_category` | `` | `` |
### `partial_product_main_subtotal` (`base_src/res/layout/partial_product_main_subtotal.xml`)
_No interactive widgets or includes_
### `partial_product_rate` (`base_src/res/layout/partial_product_rate.xml`)
- **Includes**: `partial_product_rate_date`, `partial_product_rate_day`, `partial_product_rate_month`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RadioGroup` | `rg_product_frequency` | `` | `` |
| `RadioButton` | `rb_day_wise` | `@string/day_wise` | `` |
| `RadioButton` | `rb_month_wise` | `@string/month_wise` | `` |
| `RadioButton` | `rb_date_wise` | `@string/date_wise` | `` |
| `RadioButton` | `rb_fixed_rate` | `@string/monthly` | `gone` |
| `EditText` | `rate_fix` | `0` | `` |
### `partial_product_rate_date` (`base_src/res/layout/partial_product_rate_date.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `rate_Date1` | `0` | `` |
| `EditText` | `rate_Date2` | `0` | `` |
| `EditText` | `rate_Date3` | `0` | `` |
| `EditText` | `rate_Date4` | `0` | `` |
| `EditText` | `rate_Date5` | `0` | `` |
| `EditText` | `rate_Date6` | `0` | `` |
| `EditText` | `rate_Date7` | `0` | `` |
| `EditText` | `rate_Date8` | `0` | `` |
| `EditText` | `rate_Date9` | `0` | `` |
| `EditText` | `rate_Date10` | `0` | `` |
| `EditText` | `rate_Date11` | `0` | `` |
| `EditText` | `rate_Date12` | `0` | `` |
| `EditText` | `rate_Date13` | `0` | `` |
| `EditText` | `rate_Date14` | `0` | `` |
| `EditText` | `rate_Date15` | `0` | `` |
| `EditText` | `rate_Date16` | `0` | `` |
| `EditText` | `rate_Date17` | `0` | `` |
| `EditText` | `rate_Date18` | `0` | `` |
| `EditText` | `rate_Date19` | `0` | `` |
| `EditText` | `rate_Date20` | `0` | `` |
| `EditText` | `rate_Date21` | `0` | `` |
| `EditText` | `rate_Date22` | `0` | `` |
| `EditText` | `rate_Date23` | `0` | `` |
| `EditText` | `rate_Date24` | `0` | `` |
| `EditText` | `rate_Date25` | `0` | `` |
| `EditText` | `rate_Date26` | `0` | `` |
| `EditText` | `rate_Date27` | `0` | `` |
| `EditText` | `rate_Date28` | `0` | `` |
| `EditText` | `rate_Date29` | `0` | `` |
| `EditText` | `rate_Date30` | `0` | `` |
| `EditText` | `rate_Date31` | `0` | `` |
| `EditText` | `rate_Date2_dummy` | `0` | `invisible` |
| `EditText` | `rate_Date3_dummy` | `0` | `invisible` |
### `partial_product_rate_day` (`base_src/res/layout/partial_product_rate_day.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `rate_Date32` | `0` | `` |
| `EditText` | `rate_Date33` | `0` | `` |
| `EditText` | `rate_Date34` | `0` | `` |
| `EditText` | `rate_Date35` | `0` | `` |
| `EditText` | `rate_Date36` | `0` | `` |
| `EditText` | `rate_Date37` | `0` | `` |
| `EditText` | `rate_Date38` | `0` | `` |
| `EditText` | `rate_balancer` | `0` | `invisible` |
### `partial_product_rate_month` (`base_src/res/layout/partial_product_rate_month.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `rate_Date39` | `0` | `` |
| `EditText` | `rate_Date40` | `0` | `` |
| `EditText` | `rate_Date41` | `0` | `` |
| `EditText` | `rate_Date42` | `0` | `` |
| `EditText` | `rate_Date43` | `0` | `` |
| `EditText` | `rate_Date44` | `0` | `` |
| `EditText` | `rate_Date45` | `0` | `` |
| `EditText` | `rate_Date46` | `0` | `` |
| `EditText` | `rate_Date47` | `0` | `` |
| `EditText` | `rate_Date48` | `0` | `` |
| `EditText` | `rate_Date49` | `0` | `` |
| `EditText` | `rate_Date50` | `0` | `` |
### `partial_product_subtotal` (`base_src/res/layout/partial_product_subtotal.xml`)
_No interactive widgets or includes_
### `partial_shop_customer_desc` (`base_src/res/layout/partial_shop_customer_desc.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `AutoCompleteTextView` | `et_cust_name` | `@string/customer_name_required` | `` |
| `EditText` | `et_bill_name` | `@string/customer_billing_name_required` | `` |
| `AutoCompleteTextView` | `pcd_actv_locality` | `@string/billing_area` | `` |
| `EditText` | `et_seq_no` | `@string/bill_no` | `` |
| `AutoCompleteTextView` | `et_Mobile1` | `@string/mobile_number` | `` |
| `EditText` | `et_delivery_address` | `@string/address` | `` |
### `partial_vertical_line` (`base_src/res/layout/partial_vertical_line.xml`)
_No interactive widgets or includes_
### `partial_water_product_rate` (`base_src/res/layout/partial_water_product_rate.xml`)
- **Includes**: `partial_product_rate_date`, `partial_product_rate_day`, `partial_product_rate_month`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RadioGroup` | `rg_product_frequency` | `` | `` |
| `RadioButton` | `rb_day_wise` | `@string/day_wise` | `` |
| `RadioButton` | `rb_month_wise` | `@string/month_wise` | `` |
| `RadioButton` | `rb_date_wise` | `@string/date_wise` | `` |
| `RadioButton` | `rb_fixed_rate` | `@string/extra_charge` | `gone` |
| `EditText` | `rate_fix` | `0` | `` |
### `payment_link_fragment` (`base_src/res/layout/payment_link_fragment.xml`)
- **Includes**: `partial_icon`
### `place_autocomplete_fragment` (`base_src/res/layout/place_autocomplete_fragment.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `place_autocomplete_search_input` | `@string/place_autocomplete_search_hint` | `` |
### `place_autocomplete_item_powered_by_google` (`base_src/res/layout/place_autocomplete_item_powered_by_google.xml`)
- **Includes**: `place_autocomplete_progress`
### `place_autocomplete_item_prediction` (`base_src/res/layout/place_autocomplete_item_prediction.xml`)
- **Includes**: `place_autocomplete_progress`
### `place_autocomplete_progress` (`base_src/res/layout/place_autocomplete_progress.xml`)
_No interactive widgets or includes_
### `popup_add_compliant` (`base_src/res/layout/popup_add_compliant.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_msg` | `@string/please_type_your_complaint_here` | `` |
| `Spinner` | `spn_agents` | `` | `` |
| `Spinner` | `spn_open` | `` | `` |
### `popup_before_after_expire` (`base_src/res/layout/popup_before_after_expire.xml`)
_No interactive widgets or includes_
### `popup_blocked` (`base_src/res/layout/popup_blocked.xml`)
_No interactive widgets or includes_
### `popup_comment` (`base_src/res/layout/popup_comment.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_comment` | `@string/enteryourcomment` | `` |
### `popup_follow_up` (`base_src/res/layout/popup_follow_up.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `et_followup` | `@string/enteryourfollowupmessage` | `` |
### `popup_get_premium` (`base_src/res/layout/popup_get_premium.xml`)
_No interactive widgets or includes_
### `popup_instruction` (`base_src/res/layout/popup_instruction.xml`)
_No interactive widgets or includes_
### `popup_permission` (`base_src/res/layout/popup_permission.xml`)
_No interactive widgets or includes_
### `popup_role` (`base_src/res/layout/popup_role.xml`)
_No interactive widgets or includes_
### `popup_write_permission` (`base_src/res/layout/popup_write_permission.xml`)
_No interactive widgets or includes_
### `quick_action_item` (`base_src/res/layout/quick_action_item.xml`)
_No interactive widgets or includes_
### `recycler_item` (`base_src/res/layout/recycler_item.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `CheckBox` | `checkbox_child` | `Product one` | `` |
### `recycler_item_area_full` (`base_src/res/layout/recycler_item_area_full.xml`)
- **Includes**: `partial_horizontal_grey_line`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_child` | `` | `` |
### `recycler_item_product_subscription` (`base_src/res/layout/recycler_item_product_subscription.xml`)
_No interactive widgets or includes_
### `render_type_default` (`base_src/res/layout/render_type_default.xml`)
_No interactive widgets or includes_
### `render_type_text` (`base_src/res/layout/render_type_text.xml`)
_No interactive widgets or includes_
### `roboto_calendar_week_1` (`base_src/res/layout/roboto_calendar_week_1.xml`)
_No interactive widgets or includes_
### `roboto_calendar_week_2` (`base_src/res/layout/roboto_calendar_week_2.xml`)
_No interactive widgets or includes_
### `roboto_calendar_week_3` (`base_src/res/layout/roboto_calendar_week_3.xml`)
_No interactive widgets or includes_
### `roboto_calendar_week_4` (`base_src/res/layout/roboto_calendar_week_4.xml`)
_No interactive widgets or includes_
### `roboto_calendar_week_5` (`base_src/res/layout/roboto_calendar_week_5.xml`)
_No interactive widgets or includes_
### `roboto_calendar_week_6` (`base_src/res/layout/roboto_calendar_week_6.xml`)
_No interactive widgets or includes_
### `row_available_product` (`base_src/res/layout/row_available_product.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `CheckBox` | `chk` | `` | `` |
### `row_complaint` (`base_src/res/layout/row_complaint.xml`)
_No interactive widgets or includes_
### `row_country` (`base_src/res/layout/row_country.xml`)
_No interactive widgets or includes_
### `sdp_example` (`base_src/res/layout/sdp_example.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `give_us_a_review_landmine_button` | `Rate` | `visible` |
### `search_item` (`base_src/res/layout/search_item.xml`)
_No interactive widgets or includes_
### `select_dialog_item_material` (`base_src/res/layout/select_dialog_item_material.xml`)
_No interactive widgets or includes_
### `select_dialog_multichoice_material` (`base_src/res/layout/select_dialog_multichoice_material.xml`)
_No interactive widgets or includes_
### `select_dialog_singlechoice_material` (`base_src/res/layout/select_dialog_singlechoice_material.xml`)
_No interactive widgets or includes_
### `signature_dialog` (`base_src/res/layout/signature_dialog.xml`)
_No interactive widgets or includes_
### `signature_layout` (`base_src/res/layout/signature_layout.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `etSignature` | `Signature` | `` |
| `Button` | `btnSubmitSignature` | `Submit` | `` |
### `signup_layout` (`base_src/res/layout/signup_layout.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `EditText` | `name` | `@string/business_name_label` | `` |
| `EditText` | `accountName` | `@string/mobile` | `` |
| `EditText` | `accountPassword` | `@string/password` | `` |
| `EditText` | `accountReferal` | `@string/referal_code` | `` |
| `RadioGroup` | `rg_businessType` | `` | `` |
| `RadioButton` | `rb_newspaper` | `@string/newspaper` | `` |
| `RadioButton` | `rb_shopkeeper` | `@string/shopkeeper` | `` |
| `Button` | `submit` | `@string/create_account` | `` |
### `slider_layout` (`base_src/res/layout/slider_layout.xml`)
_No interactive widgets or includes_
### `sp_example` (`base_src/res/layout/sp_example.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `give_us_a_review_landmine_button` | `Rate` | `visible` |
### `spinner_layout` (`base_src/res/layout/spinner_layout.xml`)
_No interactive widgets or includes_
### `spinner_layout1` (`base_src/res/layout/spinner_layout1.xml`)
_No interactive widgets or includes_
### `spinner_list_item` (`base_src/res/layout/spinner_list_item.xml`)
_No interactive widgets or includes_
### `ssp_example` (`base_src/res/layout/ssp_example.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `give_us_a_review_landmine_button` | `Rate` | `visible` |
### `support_simple_spinner_dropdown_item` (`base_src/res/layout/support_simple_spinner_dropdown_item.xml`)
_No interactive widgets or includes_
### `switch_layout` (`base_src/res/layout/switch_layout.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `SwitchCompat` | `switchAB` | `Automatic Bill for user` | `` |
### `toolbar_layout` (`base_src/res/layout/toolbar_layout.xml`)
_No interactive widgets or includes_
### `transaction_row` (`base_src/res/layout/transaction_row.xml`)
_No interactive widgets or includes_
### `truesdk_privacy_policy_dialog` (`base_src/res/layout/truesdk_privacy_policy_dialog.xml`)
_No interactive widgets or includes_
### `vertical_stepper_item_view_layout` (`base_src/res/layout/vertical_stepper_item_view_layout.xml`)
_No interactive widgets or includes_
### `video_item` (`base_src/res/layout/video_item.xml`)
_No interactive widgets or includes_
### `view_additional_discount` (`base_src/res/layout/view_additional_discount.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RadioGroup` | `rg_charge_option` | `` | `` |
| `RadioButton` | `rb_additional` | `@string/delivery` | `` |
| `RadioButton` | `rb_discount` | `@string/discount` | `` |
| `EditText` | `per_et_del_chrg_mnth` | `0` | `` |
### `view_bill_frequency` (`base_src/res/layout/view_bill_frequency.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RadioButton` | `rb_monthly` | `@string/every_month` | `` |
| `RadioButton` | `rb_custom` | `@string/every` | `` |
| `EditText` | `et_days` | `30` | `` |
| `RadioButton` | `rb_mmth_to_mnth` | `@string/every` | `` |
| `EditText` | `et_months` | `1` | `` |
### `view_bill_type` (`base_src/res/layout/view_bill_type.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RadioGroup` | `rg_type` | `` | `` |
| `RadioButton` | `rb_post` | `@string/postpaid` | `` |
| `RadioButton` | `rb_pre` | `@string/prepaid` | `` |
| `CheckBox` | `chk_generate` | `@string/generate_bill_save` | `gone` |
### `view_faj_check` (`base_src/res/layout/view_faj_check.xml`)
_No interactive widgets or includes_
### `view_gst_type` (`base_src/res/layout/view_gst_type.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RadioGroup` | `rg_gstType` | `` | `` |
| `RadioButton` | `rb_noGST` | `@string/label_no_gst` | `` |
| `RadioButton` | `rb_CSGST` | `@string/cgst_sgst_des_rb` | `` |
| `RadioButton` | `rb_IGST` | `@string/igst_des_rb` | `` |
### `view_opening_balance` (`base_src/res/layout/view_opening_balance.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `Button` | `btn_date_picker` | `` | `` |
| `RadioGroup` | `rg_balance_option` | `` | `` |
| `RadioButton` | `rb_outstanding_balance` | `@string/outstanding` | `` |
| `RadioButton` | `rb_advance_balance` | `@string/advance` | `` |
| `EditText` | `et_outstanding_balance` | `0` | `` |
### `view_product_additional_discount` (`base_src/res/layout/view_product_additional_discount.xml`)
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RadioGroup` | `rg_charge_option` | `` | `` |
| `RadioButton` | `rb_additional` | `@string/delivery` | `` |
| `RadioButton` | `rb_discount` | `@string/discount` | `` |
| `EditText` | `per_et_del_chrg_mnth` | `0` | `` |
### `view_quantity` (`base_src/res/layout/view_quantity.xml`)
_No interactive widgets or includes_
### `vp_image` (`base_src/res/layout/vp_image.xml`)
_No interactive widgets or includes_
### `water_bill_fragment` (`base_src/res/layout/water_bill_fragment.xml`)
- **Includes**: `partial_horizontal_black_line`, `partial_icon`, `partial_product_subtotal`
| Type | ID | Hint / Text | Visibility |
| :--- | :--- | :--- | :--- |
| `RecyclerView` | `rv_bill_item` | `` | `` |
| `Button` | `bdf_btn_edit_bill` | `@string/edit_bill` | `gone` |
| `Button` | `bdf_btn_generate` | `@string/generate_bill` | `gone` |
### `week` (`base_src/res/layout/week.xml`)
_No interactive widgets or includes_
### `widget_expandable_item_indicator` (`base_src/res/layout/widget_expandable_item_indicator.xml`)
_No interactive widgets or includes_
### `zxing_barcode_scanner` (`base_src/res/layout/zxing_barcode_scanner.xml`)
_No interactive widgets or includes_
### `zxing_capture` (`base_src/res/layout/zxing_capture.xml`)
_No interactive widgets or includes_

## `ENGINEERING_ROADMAP.md` Citation Audit
- **Checked paths**: 38
- **Missing paths**: 0
