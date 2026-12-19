export interface LoginResponse {
    accessToken: string
    tokenType: string
    expiresInSeconds: number
    username: string
    roles: string[]
    permissions: string[]
}

export async function loginRequest(
    username: string,
    password: string,
): Promise<LoginResponse> {
    const res = await fetch('/api/v1/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username, password }),
    })
    if (res.status === 401) throw new Error('Invalid username or password')
    if (res.status === 423) throw new Error('Account is locked. Try again later.')
    if (!res.ok) throw new Error('Login failed (error ' + res.status + ')')
    return (await res.json()) as LoginResponse
}