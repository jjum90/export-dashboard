import { test, expect } from '@playwright/test'
import { mockDashboardApi, mockCountriesApi, MOCK_COUNTRIES } from './helpers/apiMocks'

test.describe('국가별 수출 통계', () => {
  test.beforeEach(async ({ page }) => {
    await mockDashboardApi(page)
    await mockCountriesApi(page)
    await page.goto('/countries')
  })

  test('페이지 타이틀 표시', async ({ page }) => {
    await expect(page.getByRole('heading', { name: '국가별 수출 통계' })).toBeVisible()
  })

  test('국가 목록 렌더링', async ({ page }) => {
    // 국가 카드 목록
    const countryCards = page.locator('.grid > div')
    await expect(countryCards).toHaveCount(MOCK_COUNTRIES.length, { timeout: 5000 })
  })

  test('지역 필터 선택', async ({ page }) => {
    const regionSelect = page.locator('select').first()
    await expect(regionSelect).toBeVisible()

    await regionSelect.selectOption('동아시아')

    // 동아시아 국가만 표시 (중국, 일본)
    const countryCards = page.locator('.grid > div')
    await expect(countryCards).toHaveCount(2, { timeout: 3000 })
  })

  test('대륙 필터 선택', async ({ page }) => {
    const continentSelect = page.locator('select').nth(1)
    await continentSelect.selectOption('유럽')

    // 유럽 국가만 표시 (독일 1건)
    const countryCards = page.locator('.grid > div')
    await expect(countryCards).toHaveCount(1, { timeout: 3000 })
  })

  test('전체 지역 선택 시 모든 국가 표시', async ({ page }) => {
    // 지역 선택 후 전체로 되돌리기
    const regionSelect = page.locator('select').first()
    await regionSelect.selectOption('동아시아')
    await regionSelect.selectOption('')

    const countryCards = page.locator('.grid > div')
    await expect(countryCards).toHaveCount(MOCK_COUNTRIES.length, { timeout: 3000 })
  })

  test('국가명 키워드 검색', async ({ page }) => {
    const searchInput = page.locator('input[type="text"]')
    await searchInput.fill('중국')

    await page.waitForTimeout(300) // debounce 대기

    // 중국만 표시
    const countryCards = page.locator('.grid > div')
    await expect(countryCards).toHaveCount(1, { timeout: 3000 })
    await expect(page.getByText('중국')).toBeVisible()
  })

  test('국가 코드 검색', async ({ page }) => {
    const searchInput = page.locator('input[type="text"]')
    await searchInput.fill('USA')

    await page.waitForTimeout(300)

    const countryCards = page.locator('.grid > div')
    await expect(countryCards).toHaveCount(1, { timeout: 3000 })
    await expect(page.getByText('미국')).toBeVisible()
  })

  test('검색어 초기화 시 전체 목록 복원', async ({ page }) => {
    const searchInput = page.locator('input[type="text"]')
    await searchInput.fill('중국')
    await searchInput.clear()

    await page.waitForTimeout(300)

    const countryCards = page.locator('.grid > div')
    await expect(countryCards).toHaveCount(MOCK_COUNTRIES.length, { timeout: 3000 })
  })

  test('검색 결과 없음 처리', async ({ page }) => {
    const searchInput = page.locator('input[type="text"]')
    await searchInput.fill('존재하지않는국가XYZ')

    await page.waitForTimeout(300)

    const countryCards = page.locator('.grid > div')
    await expect(countryCards).toHaveCount(0, { timeout: 3000 })
  })
})
