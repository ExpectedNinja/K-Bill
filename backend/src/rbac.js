const RBAC_KEYS = [
  'update_sub',
  'add_customer',
  'delete_customer',
  'edit_customer',
  'edit_billing',
  'customer_status',
  'can_generate_bill',
  'KEY_CAN_CHANGE_PAYMENT_DATE',
  'change_billing_dates',
  'can_edit_bill',
  'can_adjust_balance',
  'can_delete_bill_or_payment',
  'KEY_ADD_PRODUCT',
  'KEY_DELETE_PRODUCT',
  'KEY_EDIT_PRODUCT_RATE',
  'KEY_COLLECT_PAYMEMT',
  'KEY_EDIT_PRODUCT_DETAILS',
  'KEY_SHOW_MONTHLY_COLLECTION'
];

function ownerPermissions() {
  const perms = {};
  for (const k of RBAC_KEYS) perms[k] = true;
  return perms;
}

function defaultAgentPermissions(overrides = {}) {
  const perms = {
    update_sub: false,
    add_customer: true,
    delete_customer: false,
    edit_customer: true,
    edit_billing: false,
    customer_status: false,
    can_generate_bill: true,
    KEY_CAN_CHANGE_PAYMENT_DATE: false,
    change_billing_dates: false,
    can_edit_bill: false,
    can_adjust_balance: false,
    can_delete_bill_or_payment: false,
    KEY_ADD_PRODUCT: false,
    KEY_DELETE_PRODUCT: false,
    KEY_EDIT_PRODUCT_RATE: false,
    KEY_COLLECT_PAYMEMT: true,
    KEY_EDIT_PRODUCT_DETAILS: false,
    KEY_SHOW_MONTHLY_COLLECTION: true
  };
  for (const k of RBAC_KEYS) {
    if (typeof overrides[k] === 'boolean') perms[k] = overrides[k];
  }
  return perms;
}

module.exports = { RBAC_KEYS, ownerPermissions, defaultAgentPermissions };
