import type { Page } from '@playwright/test'

export const MOCK_DASHBOARD_DATA = {
  year: 2023,
  totalExportValue: 6300000000000,
  totalCountries: 150,
  totalProducts: 1200,
  yearOverYearGrowth: 5.2,
  growthRateYoy: 5.2,
  topCountries: [
    { countryCode: 'CHN', countryName: '중국', totalValue: 1500000000000, marketShare: 23.8 },
    { countryCode: 'USA', countryName: '미국', totalValue: 1100000000000, marketShare: 17.5 },
    { countryCode: 'VNM', countryName: '베트남', totalValue: 600000000000, marketShare: 9.5 },
  ],
  topProducts: [
    { hsCode: '8542', productName: '전자집적회로', totalValue: 1300000000000, marketShare: 20.6 },
    { hsCode: '8703', productName: '승용자동차', totalValue: 700000000000, marketShare: 11.1 },
  ],
  monthlyTrends: Array.from({ length: 12 }, (_, i) => ({
    year: 2023,
    month: i + 1,
    totalValue: 500000000000 + Math.random() * 100000000000,
  })),
}

export const MOCK_COUNTRIES = [
  { id: 1, countryCode: 'CHN', countryNameKo: '중국', countryNameEn: 'China', region: '동아시아', continent: '아시아', active: true },
  { id: 2, countryCode: 'USA', countryNameKo: '미국', countryNameEn: 'United States', region: '북아메리카', continent: '아메리카', active: true },
  { id: 3, countryCode: 'VNM', countryNameKo: '베트남', countryNameEn: 'Vietnam', region: '동남아시아', continent: '아시아', active: true },
  { id: 4, countryCode: 'JPN', countryNameKo: '일본', countryNameEn: 'Japan', region: '동아시아', continent: '아시아', active: true },
  { id: 5, countryCode: 'DEU', countryNameKo: '독일', countryNameEn: 'Germany', region: '서유럽', continent: '유럽', active: true },
]

export const MOCK_PRODUCTS = [
  { id: 1, hsCode: '8542', level: 4, nameKo: '전자집적회로', nameEn: 'Integrated circuits', active: true },
  { id: 2, hsCode: '8703', level: 4, nameKo: '승용자동차', nameEn: 'Motor cars', active: true },
  { id: 3, hsCode: '8471', level: 4, nameKo: '자동자료처리기계', nameEn: 'Computing machines', active: true },
  { id: 4, hsCode: '8517', level: 4, nameKo: '전화기', nameEn: 'Telephones', active: true },
]

export async function mockDashboardApi(page: Page) {
  // 대시보드 연도별 데이터
  await page.route('**/api/export-statistics/dashboard/**', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(MOCK_DASHBOARD_DATA),
    })
  })

  // 사용 가능 연도 목록
  await page.route('**/api/export-statistics/years', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify([2023, 2022, 2021, 2020]),
    })
  })

  // 트렌드 데이터
  await page.route('**/api/export-statistics/trend**', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(MOCK_DASHBOARD_DATA.monthlyTrends),
    })
  })
}

export async function mockCountriesApi(page: Page) {
  await page.route('**/api/countries', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(MOCK_COUNTRIES),
    })
  })

  await page.route('**/api/countries/regions', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(['동아시아', '동남아시아', '북아메리카', '서유럽']),
    })
  })

  await page.route('**/api/countries/continents', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(['아시아', '아메리카', '유럽']),
    })
  })

  await page.route('**/api/countries/search**', async (route) => {
    const url = new URL(route.request().url())
    const keyword = url.searchParams.get('keyword') || ''
    const filtered = MOCK_COUNTRIES.filter(
      (c) => c.countryNameKo.includes(keyword) || c.countryCode.includes(keyword)
    )
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(filtered),
    })
  })
}

export async function mockProductsApi(page: Page) {
  await page.route('**/api/product-categories', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(MOCK_PRODUCTS),
    })
  })

  await page.route('**/api/product-categories/levels', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify([2, 4, 6]),
    })
  })

  await page.route('**/api/product-categories/main', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(MOCK_PRODUCTS.slice(0, 2)),
    })
  })

  await page.route('**/api/product-categories/search**', async (route) => {
    const url = new URL(route.request().url())
    const keyword = url.searchParams.get('keyword') || ''
    const filtered = MOCK_PRODUCTS.filter(
      (p) => p.nameKo.includes(keyword) || p.hsCode.includes(keyword)
    )
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(filtered),
    })
  })
}
