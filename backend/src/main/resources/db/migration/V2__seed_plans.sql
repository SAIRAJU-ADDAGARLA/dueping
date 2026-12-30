INSERT INTO subscription_plans (
    code, name, description, monthly_price, currency,
    max_invoices_per_month, max_customers,
    pdf_enabled, whatsapp_enabled, reports_enabled, csv_export_enabled, custom_branding_enabled, active
) VALUES
(
    'FREE',
    'Free',
    'Perfect for getting started with simple invoicing and pending payment tracking.',
    0.00,
    'INR',
    10,
    NULL,
    TRUE,
    TRUE,
    TRUE,
    FALSE,
    FALSE,
    TRUE
),
(
    'STARTER',
    'Starter',
    'Unlimited customers, unlimited invoices, PDF invoices, payment tracking, and WhatsApp reminders.',
    299.00,
    'INR',
    NULL,
    NULL,
    TRUE,
    TRUE,
    TRUE,
    FALSE,
    FALSE,
    TRUE
),
(
    'BUSINESS',
    'Business',
    'Everything in Starter plus advanced reports, CSV exports, and custom business branding.',
    499.00,
    'INR',
    NULL,
    NULL,
    TRUE,
    TRUE,
    TRUE,
    TRUE,
    TRUE,
    TRUE
);
