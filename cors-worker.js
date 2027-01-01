/**
 * 북고리 웹(브라우저)용 CORS 중계 — Cloudflare Workers 무료 플랜용 (선택 사항)
 * APK로 설치해 쓰면 필요 없습니다.
 * 사용법: Cloudflare 대시보드 → Workers & Pages → Create → "Hello World" Worker 생성
 *        → Edit code 에 이 파일 내용을 붙여넣고 Deploy
 *        → 나온 주소 뒤에 /?url= 을 붙여 앱 환경설정 "중계 주소"에 입력
 *          예) https://seojaen-proxy.내아이디.workers.dev/?url=
 * 보안: 아래 허용 목록의 도서 API 주소만 중계합니다.
 */
const ALLOW = [
  'https://www.aladin.co.kr/ttb/api/',
  'https://openapi.naver.com/v1/search/',
  'https://www.nl.go.kr/seoji/',
  'https://www.nl.go.kr/NL/search/openApi/',
  'https://apis.yes24.com/v1/goods/',
  'https://data4library.kr/api/',
  // 해외 국립도서관 (다른 언어로 쓸 때)
  'https://services.dnb.de/sru/dnb',
  'https://catalogue.bnf.fr/api/SRU',
  'https://ndlsearch.ndl.go.jp/api/opensearch',
  'https://opac.sbn.it/opacmobilegw/search.json',
];
const PASS_HEADERS = ['x-api-key', 'x-naver-client-id', 'x-naver-client-secret', 'authorization'];
const CORS = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Methods': 'GET, OPTIONS',
  'Access-Control-Allow-Headers': 'X-Api-Key, X-Naver-Client-Id, X-Naver-Client-Secret, Authorization',
  'Access-Control-Max-Age': '86400',
};
export default {
  async fetch(request) {
    if (request.method === 'OPTIONS') return new Response(null, { headers: CORS });
    const target = new URL(request.url).searchParams.get('url') || '';
    if (!ALLOW.some((p) => target.startsWith(p))) {
      return new Response('not allowed', { status: 403, headers: CORS });
    }
    const headers = {};
    for (const h of PASS_HEADERS) { const v = request.headers.get(h); if (v) headers[h] = v; }
    const r = await fetch(target, { headers });
    const out = new Response(r.body, r);
    for (const [k, v] of Object.entries(CORS)) out.headers.set(k, v);
    return out;
  },
};
