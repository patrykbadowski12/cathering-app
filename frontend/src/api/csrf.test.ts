import { afterEach, describe, expect, it, vi } from 'vitest'
import { apiClient } from '@/api/client'
import { readCsrfToken } from '@/api/csrf'

describe('csrf', () => {
  afterEach(() => {
    document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/'
    vi.restoreAllMocks()
  })

  it('reads the token from the cookie', () => {
    // given
    const cookies = 'other=1; XSRF-TOKEN=abc%2D123'

    // when
    const token = readCsrfToken(cookies)

    // then
    expect(token).toBe('abc-123')
  })

  it('sends the token header on state-changing requests only', async () => {
    // given
    document.cookie = 'XSRF-TOKEN=token-1; path=/'
    const fetchSpy = vi
      .spyOn(globalThis, 'fetch')
      .mockImplementation(() => Promise.resolve(new Response(null, { status: 202 })))

    // when
    await apiClient.POST('/api/v1/admin/auth/login-codes', { body: { email: 'anna@example.pl' } })
    await apiClient.GET('/api/v1/shop/diets')

    // then
    const [post, get] = fetchSpy.mock.calls.map(([request]) => request as Request)
    expect(post?.headers.get('X-XSRF-TOKEN')).toBe('token-1')
    expect(get?.headers.get('X-XSRF-TOKEN')).toBeNull()
  })
})
