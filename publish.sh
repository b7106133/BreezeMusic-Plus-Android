#!/usr/bin/env bash
# 一键发布：创建 GitHub 仓库 -> 推送 main + tag -> 建 Release -> 上传已签名 APK
#
# 用法：
#   GITHUB_TOKEN=ghp_xxx ./publish.sh                       # 默认 owner=b7106133 repo=BreezeMusic-Plus-Android
#   GITHUB_TOKEN=ghp_xxx ./publish.sh myrepo                # 自定义仓库名
#   GH_OWNER=someone GITHUB_TOKEN=ghp_xxx ./publish.sh      # 自定义 owner（组织）
#
# Token 需要 repo 权限（经典 PAT 勾 repo；细粒度 PAT 勾 Contents: RW + Administration: RW）。
# Token 只在本次命令的 URL 里出现，不会被写进 .git/config。
set -euo pipefail

OWNER="${GH_OWNER:-b7106133}"
REPO="${1:-BreezeMusic-Plus-Android}"
TAG="v1.8.0-kugou"
APK="$(cd "$(dirname "$0")" && pwd)/dist/BreezeMusic-1.8.0-kugou-phone.apk"
DESC="BreezeMusic 微风音乐（酷狗概念版第三方客户端）自编译分支：变速变调、46 款音效、全玻璃水波背景"

: "${GITHUB_TOKEN:?请先导出 GITHUB_TOKEN=你的 PAT}"

api() { # api <method> <path> [curl args...]
  local method="$1" path="$2"; shift 2
  curl -sS -X "$method" \
    -H "Authorization: Bearer ${GITHUB_TOKEN}" \
    -H "Accept: application/vnd.github+json" \
    -H "X-GitHub-Api-Version: 2022-11-28" \
    "https://api.github.com${path}" "$@"
}

echo "== 1/5 校验 token =="
login=$(api GET /user | python3 -c 'import json,sys;print(json.load(sys.stdin).get("login",""))')
[ -n "$login" ] || { echo "token 无效"; exit 1; }
echo "   已认证为 ${login}"

echo "== 2/5 确保仓库 ${OWNER}/${REPO} 存在 =="
if api GET "/repos/${OWNER}/${REPO}" | grep -q '"full_name"'; then
  echo "   已存在，直接推送"
else
  api POST /user/repos -d "{\"name\":\"${REPO}\",\"description\":\"${DESC}\",\"private\":false,\"has_issues\":true}" \
    | python3 -c 'import json,sys;d=json.load(sys.stdin);print("   已创建:",d.get("full_name") or d)'
fi

echo "== 3/5 推送 main 与 tag =="
git push "https://x-access-token:${GITHUB_TOKEN}@github.com/${OWNER}/${REPO}.git" refs/heads/main:refs/heads/main --force
git push "https://x-access-token:${GITHUB_TOKEN}@github.com/${OWNER}/${REPO}.git" "refs/tags/${TAG}:refs/tags/${TAG}" --force

echo "== 4/5 建 Release ${TAG} =="
rel_id=$(api POST "/repos/${OWNER}/${REPO}/releases" \
  -d "{\"tag_name\":\"${TAG}\",\"name\":\"BreezeMusic Fork ${TAG}\",\"body\":$(python3 -c 'import json,sys;print(json.dumps(open(sys.argv[1],encoding="utf-8").read()))' docs/RELEASE_NOTES.md),\"draft\":false,\"prerelease\":false}" \
  | python3 -c 'import json,sys;d=json.load(sys.stdin);print(d.get("id",""))')
if [ -z "$rel_id" ]; then
  echo "   Release 已存在，取回 id"
  rel_id=$(api GET "/repos/${OWNER}/${REPO}/releases/tags/${TAG}" | python3 -c 'import json,sys;print(json.load(sys.stdin).get("id",""))')
fi

echo "== 5/5 上传 APK 资产 =="
if [ -f "$APK" ]; then
  name=$(basename "$APK")
  curl -sS -X POST \
    -H "Authorization: Bearer ${GITHUB_TOKEN}" \
    -H "Content-Type: application/vnd.android.package-archive" \
    --data-binary "@${APK}" \
    "https://uploads.github.com/repos/${OWNER}/${REPO}/releases/${rel_id}/assets?name=${name}" \
    | python3 -c 'import json,sys;d=json.load(sys.stdin);print("   资产:",d.get("browser_download_url") or d.get("message"))'
else
  echo "   跳过：未找到 ${APK}（把 APK 放到 dist/ 下再跑）"
fi

echo "完成：https://github.com/${OWNER}/${REPO}/releases/tag/${TAG}"
