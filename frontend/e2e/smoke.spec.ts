import { test, expect, request as playwrightRequest } from '@playwright/test'

let backendOk = false

test.beforeAll(async () => {
  const ctx = await playwrightRequest.newContext({ baseURL: 'http://127.0.0.1:9092' })
  try {
    const res = await ctx.get('/api/health')
    backendOk = res.ok()
  } catch {
    backendOk = false
  } finally {
    await ctx.dispose()
  }
})

test.beforeEach(({}, testInfo) => {
  test.skip(!backendOk, '请先启动后端：cd backend && mvn spring-boot:run（监听 9092）')
})

test.describe('AiCoze 界面烟测', () => {
  test('默认页展示智能体与刷新', async ({ page }) => {
    await page.goto('/')
    await expect(page.getByRole('heading', { level: 1, name: 'AiCoze' })).toBeVisible()
    await expect(
      page.getByRole('heading', { level: 2, name: '智能体', exact: true }),
    ).toBeVisible()
    await page.getByRole('button', { name: '刷新列表' }).click()
    const emptyOrTable = page.getByText('暂无数据，请先创建。').or(page.locator('table'))
    await expect(emptyOrTable).toBeVisible()
  })

  test('系统配置路由与标题', async ({ page }) => {
    await page.goto('/')
    await page.getByRole('navigation').getByRole('link', { name: '系统配置' }).click()
    await expect(page).toHaveURL(/\/settings$/)
    await expect(page.getByRole('heading', { level: 2, name: '系统配置' })).toBeVisible()
  })

  test('智能体页可打开试跑弹窗并关闭', async ({ page }) => {
    await page.goto('/')
    const tryButtons = page.getByRole('button', { name: '试跑' })
    if ((await tryButtons.count()) === 0) {
      test.skip(true, '列表无智能体，跳过试跑弹窗用例')
      return
    }
    await tryButtons.first().click()
    await expect(page.getByRole('heading', { name: /试跑：/ })).toBeVisible()
    await page.getByRole('button', { name: '关闭' }).click()
    await expect(page.getByRole('heading', { name: /试跑：/ })).not.toBeVisible()
  })
})
