import { test, expect } from '@playwright/test'
import { mockDashboardApi, mockCountriesApi, mockProductsApi } from './helpers/apiMocks'

test.describe('네비게이션', () => {
  test.beforeEach(async ({ page }) => {
    await mockDashboardApi(page)
    await mockCountriesApi(page)
    await mockProductsApi(page)
  })

  test('대시보드로 기본 리다이렉트', async ({ page }) => {
    await page.goto('/')
    await expect(page).toHaveURL(/\/dashboard/)
  })

  test('네비게이션 바 메뉴 항목 존재', async ({ page }) => {
    await page.goto('/dashboard')

    await expect(page.getByRole('link', { name: /대시보드/i })).toBeVisible()
    await expect(page.getByRole('link', { name: /국가별/i })).toBeVisible()
    await expect(page.getByRole('link', { name: /품목별/i })).toBeVisible()
  })

  test('국가별 페이지 이동', async ({ page }) => {
    await page.goto('/dashboard')
    await page.getByRole('link', { name: /국가별/i }).click()

    await expect(page).toHaveURL(/\/countries/)
    await expect(page.getByRole('heading', { name: '국가별 수출 통계' })).toBeVisible()
  })

  test('품목별 페이지 이동', async ({ page }) => {
    await page.goto('/dashboard')
    await page.getByRole('link', { name: /품목별/i }).click()

    await expect(page).toHaveURL(/\/products/)
    await expect(page.getByRole('heading', { name: '품목별 수출 통계' })).toBeVisible()
  })

  test('각 페이지에서 뒤로 이동', async ({ page }) => {
    await page.goto('/countries')
    await page.goBack()
    await expect(page).toHaveURL(/\/dashboard/)
  })
})
