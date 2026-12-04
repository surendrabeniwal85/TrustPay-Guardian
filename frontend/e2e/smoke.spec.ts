import { test, expect } from '@playwright/test';

test.describe('TrustPay Guardian Customer Flow Smoke Test', () => {
  test('open home page, sign in as seeded customer, load notifications, and log out', async ({ page }) => {
    // 1. Open home page
    await page.goto('/');
    await expect(page).toHaveTitle(/TrustPay Guardian/i);
    await expect(page.getByText(/Educational Digital Banking Platform/i)).toBeVisible();
    await expect(page.getByText(/Architecture & Feature Walkthroughs/i)).toHaveCount(0);

    // 2. Navigate to login
    await page.goto('/login');
    await expect(page).toHaveURL(/.*login/);

    // 3. Authenticate with seeded customer credentials
    await page.getByPlaceholder('name@example.com').fill('john.doe@example.com');
    await page.getByPlaceholder('Enter password').fill('DemoSeedPassword123!');
    await page.getByRole('button', { name: /^Sign In$/i }).click();

    // 4. Verify arrival on Customer Dashboard
    await expect(page).toHaveURL(/.*app\/dashboard/);
    await expect(page.getByText(/Total Ledger Balance/i)).toBeVisible();
    await expect(page.getByText(/Send Money/i).first()).toBeVisible();

    // 5. Verify notifications page loads cleanly (no 500 LazyInitializationException)
    await page.getByRole('link', { name: /Notifications/i }).click();
    await expect(page).toHaveURL(/.*app\/notifications/);
    await expect(page.getByText(/Welcome to TrustPay Guardian/i)).toBeVisible();

    // 6. Sign out via user dropdown
    await page.getByRole('button', { name: /John/i }).click();
    await page.getByRole('button', { name: /Sign Out/i }).click();
    await expect(page).toHaveURL(/.*login/);
  });
});
