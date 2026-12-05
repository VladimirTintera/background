#!/bin/zsh

# Releases the version set in gradle.properties: runs the checks, pushes main and, after confirmation, pushes the
# tag that makes .github/workflows/publish.yml publish to Maven Central.
#
# Before running it: set `version=X.Y.Z` (no -SNAPSHOT) in gradle.properties and commit it to main.
# One release is about 2,900 files, so keep the Central Portal monthly file limit in mind (docs/development.md).

set -e

REMOTE="origin"
MAIN_BRANCH="main"
REPO="VladimirTintera/background"
CURRENT_BRANCH=$(git branch --show-current)

echo "🚦 Releasing from branch '$CURRENT_BRANCH'"

if [ "$CURRENT_BRANCH" != "$MAIN_BRANCH" ]; then
    echo "❌ Releases are made from '$MAIN_BRANCH' only."
    exit 1
fi

if ! git diff-index --quiet HEAD --; then
    echo "❌ The working tree has uncommitted changes. Commit or stash them first."
    exit 1
fi

git fetch "$REMOTE" --tags
if [ "$(git rev-parse HEAD)" != "$(git rev-parse "$REMOTE/$MAIN_BRANCH")" ]; then
    if git merge-base --is-ancestor "$REMOTE/$MAIN_BRANCH" HEAD; then
        echo "ℹ️ Local '$MAIN_BRANCH' has unpushed commits; they are pushed with the release."
    else
        echo "❌ Local '$MAIN_BRANCH' is behind '$REMOTE/$MAIN_BRANCH'. Run 'git pull' first."
        exit 1
    fi
fi

VERSION_PROP=$(grep "^version=" gradle.properties | cut -d'=' -f2)
if [[ "$VERSION_PROP" == *-SNAPSHOT ]]; then
    echo "❌ gradle.properties has a SNAPSHOT version ($VERSION_PROP)."
    echo "   Set the release version and commit it: 'Prepare release vX.Y.Z'."
    exit 1
fi
TAG="v$VERSION_PROP"
if git rev-parse -q --verify "refs/tags/$TAG" > /dev/null; then
    echo "❌ Tag '$TAG' already exists."
    exit 1
fi

echo "🧪 Running checks..."
./gradlew clean check

echo "🚀 Pushing '$MAIN_BRANCH' to '$REMOTE'..."
git push "$REMOTE" "$MAIN_BRANCH"

echo -n "❓ Create and push tag '$TAG'? This publishes to Maven Central. [y/N]: "
read -r choice
if [[ ! "$choice" =~ ^[Yy]$ ]]; then
    echo "⏭️ Tag skipped."
    exit 0
fi

PREVIOUS_TAG=$(git describe --tags --abbrev=0 --match 'v*' 2>/dev/null || true)

git tag -a "$TAG" -m "Release $TAG"
git push "$REMOTE" "$TAG"
echo "✅ Tag '$TAG' pushed; the publish workflow is running: https://github.com/$REPO/actions"

if command -v gh &> /dev/null; then
    if [ -n "$PREVIOUS_TAG" ]; then
        NOTES_ARGS=(--generate-notes --notes-start-tag "$PREVIOUS_TAG")
    else
        NOTES_ARGS=(--generate-notes)
    fi
    if gh release create "$TAG" --repo "$REPO" --title "Release $TAG" "${NOTES_ARGS[@]}"; then
        echo "✅ GitHub Release '$TAG' created."
    else
        echo "❌ Could not create the GitHub Release (is 'gh auth login' done?): https://github.com/$REPO/releases/new?tag=$TAG"
    fi
else
    echo "ℹ️ Create the GitHub Release by hand: https://github.com/$REPO/releases/new?tag=$TAG"
fi
