import { createRemoteJWKSet, errors, jwtVerify } from 'jose';

const PUBLIC_KEYS_URL = 'https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com';
const TOKEN_PATTERN = /^Bearer (\S+)$/;

const publicKeys = createRemoteJWKSet(new URL(PUBLIC_KEYS_URL));

export async function findUserId(request: Request, projectId: string): Promise<string | undefined> {
  const token = TOKEN_PATTERN.exec(request.headers.get('Authorization') ?? '')?.[1];
  if (token === undefined) return undefined;

  try {
    const { payload } = await jwtVerify(token, publicKeys, {
      algorithms: ['RS256'],
      audience: projectId,
      issuer: `https://securetoken.google.com/${projectId}`,
      requiredClaims: ['exp', 'sub'],
    });
    return payload.sub || undefined;
  } catch (error: unknown) {
    if (error instanceof errors.JOSEError && !(error instanceof errors.JWKSTimeout)) return undefined;
    throw error;
  }
}
