(function (root, factory) {
  if (typeof module === 'object' && module.exports) {
    module.exports = factory();
  } else {
    root.KBillRoles = factory();
  }
}(typeof self !== 'undefined' ? self : this, function () {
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

  const BUSINESS_VERTICALS = [
    { id: 'shopkeeper', label: 'Shopkeeper / Khata', archetype: 'khata', unit: 'item' },
    { id: 'cable', label: 'Cable TV', archetype: 'subscription', unit: 'pack', hasHardware: true },
    { id: 'isp', label: 'ISP / Broadband', archetype: 'subscription', unit: 'plan', hasHardware: true },
    { id: 'gym', label: 'Gym / Fitness', archetype: 'subscription', unit: 'membership' },
    { id: 'coaching', label: 'Coaching Classes', archetype: 'subscription', unit: 'batch' },
    { id: 'rent', label: 'Rent / Apartment', archetype: 'subscription', unit: 'unit' },
    { id: 'water', label: 'Water Supply', archetype: 'daily', unit: 'can' },
    { id: 'milk', label: 'Milk Supply', archetype: 'daily', unit: 'litre' },
    { id: 'tiffin', label: 'Tiffin Supply', archetype: 'daily', unit: 'tiffin' },
    { id: 'dhobi', label: 'Dhobi / Laundry', archetype: 'daily', unit: 'piece' },
    { id: 'collection_agent', label: 'Collection Agent', archetype: 'agent', unit: 'bill' },
    { id: 'newspaper', label: 'Newspaper / Magazine', archetype: 'newspaper_other', unit: 'copy' },
    { id: 'other', label: 'Other Business', archetype: 'newspaper_other', unit: 'service' }
  ];

  function getVertical(id) {
    return BUSINESS_VERTICALS.find(v => v.id === id) || BUSINESS_VERTICALS[0];
  }

  function getArchetype(verticalId, roleName) {
    if (roleName === 'collection_agent') return 'agent';
    return getVertical(verticalId).archetype;
  }

  function ownerPermissions() {
    const p = {};
    for (const k of RBAC_KEYS) p[k] = true;
    return p;
  }

  function can(userOrPerms, flag) {
    if (!userOrPerms) return true;
    if (userOrPerms.role_name === 'owner') return true;
    const perms = userOrPerms.rbac || userOrPerms;
    if (!perms || typeof perms !== 'object') return false;
    return Boolean(perms[flag]);
  }

  return {
    RBAC_KEYS,
    BUSINESS_VERTICALS,
    getVertical,
    getArchetype,
    ownerPermissions,
    can
  };
}));
