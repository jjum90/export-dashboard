import { test, expect } from '@playwright/test'
import { mockDashboardApi, mockCountriesApi, mockProductsApi } from './helpers/apiMocks'

test.describe('대시보드', () => {
  test.beforeEach(async ({ page }) => {
    await mockDashboardApi(page)
    await mockCountriesApi(page)
    await mockProductsApi(page)
    await page.goto('/dashboard')
  })

  test('페이지 타이틀 표시', async ({ page }) => {
    await expect(page.getByRole('heading', { name: '수출 통계 대시보드' })).toBeVisible()
  })

  test('로딩 완료 후 대시보드 콘텐츠 렌더링', async ({ page }) => {
    // 로딩 스피너 사라짐 확인
    await expect(page.locator('.animate-spin')).not.toBeVisible({ timeout: 5000 })

    // 서머리 카드 4개 렌더링
    const summaryCards = page.locator('.grid > div').first().locator('.card, [class*="summary"]')
    await expect(page.getByText('총 수출액')).toBeVisible()
    await expect(page.getByText('수출 국가')).toBeVisible()
    await expect(page.getByText('수출 품목')).toBeVisible()
    await expect(page.getByText('전년 대비')).toBeVisible()
  })

  test('년도 선택기 표시', async ({ page }) => {
    // 네비게이션 바의 연도 선택기
    const yearSelector = page.locator('select').first()
    await expect(yearSelector).toBeVisible()
    await expect(yearSelector.locator('option')).toHaveCount(4) // 2020~2023
  })

  test('년도 변경 시 데이터 재로드', async ({ page }) => {
    let apiCallCount = 0
    page.on('request', (req) => {
      if (req.url().includes('/export-statistics/dashboard/')) {
        apiCallCount++
      }
    })

    const yearSelector = page.locator('select').first()
    await yearSelector.selectOption('2022')

    // 재호출 확인
    await page.waitForTimeout(500)
    expect(apiCallCount).toBeGreaterThanOrEqual(1)
  })

  test('차트 섹션 렌더링', async ({ page }) => {
    await expect(page.locator('.animate-spin')).not.toBeVisible({ timeout: 5000 })

    // canvas 요소 (Chart.js 렌더링)
    const charts = page.locator('canvas')
    await expect(charts).toHaveCount(3, { timeout: 5000 })
  })

  test('오류 상태 표시', async ({ page }) => {
    await page.route('**/api/export-statistics/dashboard/**', async (route) => {
      await route.fulfill({ status: 500, body: 'Internal Server Error' })
    })

    await page.goto('/dashboard')

    await expect(page.getByText('오류가 발생했습니다')).toBeVisible({ timeout: 5000 })
  })
})
