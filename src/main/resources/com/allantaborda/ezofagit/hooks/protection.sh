# EzofaGit - Git client with a Java Swing interface
# Copyright (C) 2026 Allan Taborda dos Santos
#
# This program is free software: you can redistribute it and/or modify it under the terms of the GNU General
# Public License as published by the Free Software Foundation, version 3 of the License.
#
# This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the
# implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
# for more details.
#
# You should have received a copy of the GNU General Public License along with this program. If not, see
# <https://www.gnu.org/licenses/>.

# Blocks changes to protected branches outside EzofaGit too. EzofaGit copies this text to the repository
# configuration and appends to it: run_hook <hook>. Git completes it with the arguments it passes to the hook.
#
# It must work with any POSIX shell, since sh is bash on Windows but dash on some Linux distributions.
#
# On Windows, each program that runs costs tens of milliseconds, and git calls the hooks several times per
# command. For this reason, whatever does not involve a branch ends without running any.

# Each value read is the repository path, a tab and the branch name.
read_protected() {
    [ -z "$protected" ] || return 0
    protected=$(git config --get-all ezofagit.protected | while IFS= read -r line; do
        printf '%s\n' "${line##*	}"
    done)
}

# EzofaGit defines name_match, with the options of grep. On Windows, they ignore case, because git accepts "Master"
# there as another name for "master"; on Linux, they are two different branches.
is_protected() {
    read_protected
    printf '%s\n' "$protected" | grep "$name_match" -- "$1"
}

# Writes the text saved by EzofaGit, in its language, with {0} replaced with the value.
write_text() {
    text=$(git config "ezofagit.$1")
    placeholder='{0}'
    before=${text%%"$placeholder"*}
    after=${text#*"$placeholder"}
    printf 'EzofaGit: %s%s%s\n' "$before" "$2" "$after" >&2
}

# During a rebase, HEAD is outside the branch; the one being rewritten is what counts.
current_branch() {
    reference=$(git symbolic-ref -q HEAD) ||
        reference=$(cat "$(git rev-parse --git-path rebase-merge/head-name)" \
            "$(git rev-parse --git-path rebase-apply/head-name)" 2>/dev/null)
    printf '%s\n' "${reference#refs/heads/}"
}

# Only accepts commits that are already in the tracked remote branch or, without one, in any remote branch.
came_from_remote() {
    tracked=$(git for-each-ref --format='%(upstream)' "$2")
    case $tracked in
        refs/remotes/*) git merge-base --is-ancestor "$1" "$tracked" 2>/dev/null ;;
        *) [ -n "$(git for-each-ref --count=1 --contains "$1" refs/remotes 2>/dev/null)" ] ;;
    esac
}

check_reference() { # old value, new value, reference
    is_protected "${3#refs/heads/}" || return 0
    current=$(git rev-parse -q --verify "$3") || return 0 # The branch is being created.
    [ "$2" != "$current" ] || return 0
    case $2 in
        *[!0]*)
            if git merge-base --is-ancestor "$current" "$2" 2>/dev/null && came_from_remote "$2" "$3"; then
                return 0
            fi
            write_text message "${3#refs/heads/}"
            # In a merge without a commit of its own, git changes the files before asking the hook. This command
            # returns them to what they were, without losing other changes.
            case $GIT_REFLOG_ACTION in
                *rebase*) ;;
                merge*|pull*)
                    if [ ! -f "$(git rev-parse --git-path MERGE_HEAD)" ]; then
                        write_text undo "git read-tree -m -u $(git rev-parse --short "$2") HEAD"
                    fi ;;
            esac
            return 1 ;;
        *)
            # git gc deletes the branch file after copying it to packed-refs; the branch still exists.
            case $1 in
                *[!0]*) ! grep -Fqx "$1 $3" "$(git rev-parse --git-common-dir)/packed-refs" 2>/dev/null || return 0 ;;
            esac
            write_text message "${3#refs/heads/}"
            return 1 ;;
    esac
}

run_hook() {
    hook=$1
    shift
    case $hook in
        pre-commit|pre-merge-commit|pre-rebase)
            branch=
            [ "$hook" != pre-rebase ] || branch=${2#refs/heads/}
            [ -n "$branch" ] || branch=$(current_branch)
            if [ -n "$branch" ] && is_protected "$branch"; then
                write_text message "$branch"
                [ "$hook" != pre-merge-commit ] || write_text undo "git merge --abort"
                exit 1
            fi ;;
        pre-push)
            read_protected
            # The branch can have another name on the remote.
            destinations=$(printf '%s\n' "$protected" | while read -r branch; do
                printf 'refs/heads/%s\n' "$branch"
                git for-each-ref --format='%(upstream:remoteref)' "refs/heads/$branch"
            done | grep .)
            while read -r source commit destination rest; do
                if printf '%s\n' "$destinations" | grep "$name_match" -- "$destination"; then
                    write_text pushmessage "${destination#refs/heads/}"
                    exit 1
                fi
            done ;;
        reference-transaction)
            # Git reports each stage of the reference changes, but only at this one can they still be refused.
            [ "$1" = prepared ] || exit 0
            while read -r old new reference; do
                case $reference in
                    refs/heads/*) check_reference "$old" "$new" "$reference" || exit 1 ;;
                esac
            done ;;
    esac
    exit 0
}
