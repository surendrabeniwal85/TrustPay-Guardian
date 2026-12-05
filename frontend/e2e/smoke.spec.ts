import { test, expect } from '@playwright/test';

test.describe('TrustPay Guardian Real User Registration & Auth Flow', () => {
  test('home page hides tech-stack badges, user registers, views notifications, logs out, and signs back in', async ({ page }) => {
    const uniqueSuffix = Date.now().toString().slice(-8);
    const uniqueEmail = `e2e.user.${uniqueSuffix}@example.com`;
    const uniquePhone = `98${uniqueSuffix}`;
    const password = 'E2eUser@123!';

    // 1. Open home page & verify tech-stack badges and video section are removed
    await page.goto('/');
    await expect(page).toHaveTitle(/TrustPay Guardian/i);
    await expect(page.getByText(/Educational Digital Banking Platform/i).first()).toBeVisible();
    await expect(page.getByText(/Java 25 LTS/i)).toHaveCount(0);
    await expect(page.getByText(/Architecture & Feature Walkthroughs/i)).toHaveCount(0);

    // 2. Register a real user account
    await page.goto('/register');
    await expect(page).toHaveURL(/.*register/);

    await page.getByPlaceholder('e.g. Rahul Sharma').fill('E2E Test Customer');
    await page.getByPlaceholder('name@example.com').fill(uniqueEmail);
    await page.getByPlaceholder('9876543210').fill(uniquePhone);
    await page.getByPlaceholder(/Minimum 8 characters/i).fill(password);
    await page.getByRole('button', { name: /Complete Registration/i }).click();

    // 3. Verify arrival on Customer Dashboard
    await expect(page).toHaveURL(/.*app\/dashboard/);
    await expect(page.getByText(/Total Ledger Balance/i)).toBeVisible();
    await expect(page.getByText(/Send Money/i).first()).toBeVisible();

    // 4. Verify notifications page loads cleanly
    await page.getByRole('link', { name: /Notifications/i }).click();
    await expect(page).toHaveURL(/.*app\/notifications/);
    await expect(page.getByText(/Welcome to TrustPay Guardian/i)).toBeVisible();

    // 5. Sign out via user dropdown
    await page.getByRole('button', { name: /E2E/i }).click();
    await page.getByRole('button', { name: /Sign Out/i }).click();
    await expect(page).toHaveURL(/.*login/);

    // 6. Verify demo 1-click switcher is removed and sign back in with newly registered user
    await expect(page.getByText(/Demo 1-Click Persona Sign-In/i)).toHaveCount(0);
    await page.getByPlaceholder('name@example.com').fill(uniqueEmail);
    await page.getByPlaceholder('Enter password').fill(password);
    await page.getByRole('button', { name: /^Sign In$/i }).click();

    await expect(page).toHaveURL(/.*app\/dashboard/);
    await expect(page.getByText(/Total Ledger Balance/i)).toBeVisible();
  });
});
