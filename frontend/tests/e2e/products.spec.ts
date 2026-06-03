import { test, expect } from '@playwright/test'
import { mockDashboardApi, mockProductsApi, MOCK_PRODUCTS } from './helpers/apiMocks'

test.describe('품목별 수출 통계', () => {
  test.beforeEach(async ({ page }) => {
    await mockDashboardApi(page)
    await mockProductsApi(page)
    await page.goto('/products')
  })

  test('페이지 타이틀 표시', async ({ page }) => {
    await expect(page.getByRole('heading', { name: '품목별 수출 통계' })).toBeVisible()
  })

  test('품목 목록 렌더링', async ({ page }) => {
    const productCards = page.locator('.grid > div')
    await expect(productCards).toHaveCount(MOCK_PRODUCTS.length, { timeout: 5000 })
  })

  test('HS코드 레벨 필터', async ({ page }) => {
    const levelSelect = page.locator('select').first()
    await expect(levelSelect).toBeVisible()

    // 4자리 레벨 선택 (전체가 4자리이므로 4건 모두 표시)
    await levelSelect.selectOption('4')
    const productCards = page.locator('.grid > div')
    await expect(productCards).toHaveCount(4, { timeout: 3000 })
  })

  test('품목명 검색', async ({ page }) => {
    const searchInput = page.locator('input[type="text"]')
    await searchInput.fill('전자집적회로')

    await page.waitForTimeout(300)

    const productCards = page.locator('.grid > div')
    await expect(productCards).toHaveCount(1, { timeout: 3000 })
    await expect(page.getByText('전자집적회로')).toBeVisible()
  })

  test('HS코드 검색', async ({ page }) => {
    const searchInput = page.locator('input[type="text"]')
    await searchInput.fill('8542')

    await page.waitForTimeout(300)

    await expect(page.getByText('전자집적회로')).toBeVisible()
  })

  test('검색어 초기화 시 전체 목록 복원', async ({ page }) => {
    const searchInput = page.locator('input[type="text"]')
    await searchInput.fill('전자집적회로')
    await searchInput.clear()

    await page.waitForTimeout(300)

    const productCards = page.locator('.grid > div')
    await expect(productCards).toHaveCount(MOCK_PRODUCTS.length, { timeout: 3000 })
  })

  test('HS코드 배지 표시', async ({ page }) => {
    const hsBadge = page.locator('.bg-blue-100').first()
    await expect(hsBadge).toBeVisible()
  })

  test('레벨 배지 표시', async ({ page }) => {
    const levelBadge = page.locator('.bg-gray-100').first()
    await expect(levelBadge).toBeVisible()
    await expect(levelBadge).toContainText('자리')
  })

  test('상세보기 버튼 표시', async ({ page }) => {
    const detailButton = page.getByRole('button', { name: '상세보기' }).first()
    await expect(detailButton).toBeVisible()
  })

  test('검색 결과 없음 처리', async ({ page }) => {
    const searchInput = page.locator('input[type="text"]')
    await searchInput.fill('존재하지않는품목ZZZZZ')

    await page.waitForTimeout(300)

    const productCards = page.locator('.grid > div').filter({ hasText: 'HS' })
    await expect(productCards).toHaveCount(0, { timeout: 3000 })
  })

  test('필터 초기화 후 전체 목록 표시', async ({ page }) => {
    const levelSelect = page.locator('select').first()
    await levelSelect.selectOption('4')
    await levelSelect.selectOption('')

    const productCards = page.locator('.grid > div')
    await expect(productCards).toHaveCount(MOCK_PRODUCTS.length, { timeout: 3000 })
  })
})
