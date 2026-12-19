#!/bin/zsh

# Releases the version set in gradle.properties: runs the checks and, after confirmation, pushes the tag that makes
# .github/workflows/publish.yml publish to Maven Central and then create the GitHub Release.
#
# Before running it: set `version=X.Y.Z` (no -SNAPSHOT) in gradle.properties in a pull request labelled `internal`,
# merge it and pull main. The ruleset on main accepts changes only through pull requests, so the script pushes no
# commits, only the tag, and it tags exactly the commit CI checked on main.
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
        echo "❌ Local '$MAIN_BRANCH' has commits that are not on '$REMOTE/$MAIN_BRANCH'. Changes reach '$MAIN_BRANCH'"
        echo "   only through pull requests: move them to a branch, open a pull request and release once it is merged."
        exit 1
    else
        echo "❌ Local '$MAIN_BRANCH' is behind '$REMOTE/$MAIN_BRANCH'. Run 'git pull' first."
        exit 1
    fi
fi

VERSION_PROP=$(grep "^version=" gradle.properties | cut -d'=' -f2)
if [[ "$VERSION_PROP" == *-SNAPSHOT ]]; then
    echo "❌ gradle.properties has a SNAPSHOT version ($VERSION_PROP)."
    echo "   Set the release version in a pull request labelled 'internal' ('Prepare release vX.Y.Z'), merge it"
    echo "   and pull '$MAIN_BRANCH'."
    exit 1
fi
TAG="v$VERSION_PROP"
if git rev-parse -q --verify "refs/tags/$TAG" > /dev/null; then
    echo "❌ Tag '$TAG' already exists."
    exit 1
fi

echo "🧪 Running checks..."
./gradlew clean check

echo -n "❓ Create and push tag '$TAG'? This publishes to Maven Central. [y/N]: "
read -r choice
if [[ ! "$choice" =~ ^[Yy]$ ]]; then
    echo "⏭️ Tag skipped."
    exit 0
fi

git tag -a "$TAG" -m "Release $TAG"
git push "$REMOTE" "$TAG"
echo "✅ Tag '$TAG' pushed. The publish workflow uploads to Maven Central and then creates the GitHub Release"
echo "   with notes generated from the labelled pull requests: https://github.com/$REPO/actions"
