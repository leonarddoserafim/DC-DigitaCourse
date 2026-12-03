import { test as base, expect } from '@playwright/test'

export const TOKEN_KEY = 'digitacourse:token:v1'
export const REFRESH_KEY = 'digitacourse:refresh:v1'

// A restauração da demo exige uma sessão autenticada desde a Entrega 11.
// O login demo garante um access token válido; a restauração devolve uma
// sessão nova, porque revoga as sessões anteriores da conta demo.
export async function restoreDemo(request) {
  const login = await request.post('/api/auth/demo')
  if (!login.ok()) {
    throw new Error(
      `Não foi possível entrar na conta demo (${login.status()}): ${await login.text()}`,
    )
  }
  const session = await login.json()

  const response = await request.post('/api/me/restore-demo', {
    headers: { Authorization: `Bearer ${session.token}` },
  })
  if (!response.ok()) {
    throw new Error(
      `Não foi possível restaurar a conta demo (${response.status()}): ${await response.text()}`,
    )
  }
  return response.json()
}

export const test = base.extend({
  demo: async ({ page, request }, use) => {
    const session = await restoreDemo(request)

    await page.goto('/')
    await page.evaluate(
      ({ tokenKey, refreshKey, token, refreshToken }) => {
        window.localStorage.setItem(tokenKey, token)
        if (refreshToken) window.localStorage.setItem(refreshKey, refreshToken)
      },
      {
        tokenKey: TOKEN_KEY,
        refreshKey: REFRESH_KEY,
        token: session.token,
        refreshToken: session.refreshToken,
      },
    )
    await page.goto('/app')
    await expect(page.locator('.app-shell')).toBeVisible()

    await use({ page, session })

    await restoreDemo(request)
  },
})

export { expect }
