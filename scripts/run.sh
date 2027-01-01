#!/bin/sh
#
# Prepares one of the server project's run tasks with Gradle, then runs it directly, without Gradle in between.
#
# Gradle is invoked first to bring everything up to date and to write launch files,
# then the JVM is started with exec, so it gets this terminal and signals directly.
# On Windows, run this script from Git Bash.
#
# Based on the launch script template from run-task (https://github.com/jpenilla/run-task), with a
# mode argument to pick the run task. When updating run-task, update this script to match its template.
#

set -e

format=1
# Where this checkout keeps things. Forks or other layouts may need to change these.
# The Gradle root (where gradlew is), relative to this script's directory
root_dir_relative=..
# The project that has the run tasks
server_project=paper-server

script_name=$(basename -- "$0")
# Resolve symlinks to this script, like gradlew does, so the paths below are relative to the real file
script_path=$0
while [ -h "$script_path" ]; do
  link=$(ls -ld "$script_path")
  link=${link#*' -> '}
  case $link in
    /*) script_path=$link ;;
    *) script_path=$(dirname -- "$script_path")/$link ;;
  esac
done
script_dir=$(CDPATH='' cd -- "$(dirname -- "$script_path")" && pwd -P)
root_dir=$script_dir/$root_dir_relative

usage() {
  cat <<USAGE
Usage: $script_name <mode> [options] [-- server-args...]

Prepares one of $server_project's run tasks with Gradle, then runs it directly,
without Gradle in between.

Modes:
  dev              runDevServer: from compiled classes, without building a jar
  server           runServer: from the server jar
  bundler          runBundler: from the bundler jar
  paperclip        runPaperclip: from the Paperclip jar

Options:
  --prepare        Run Gradle and write the launch files, then exit
  --no-build       Skip Gradle and launch using the last written launch files
  --debug[=ADDR]   Listen for a debugger on ADDR ([HOST:]PORT, default
                   localhost:5005)
  --debug-wait[=ADDR]
                   Like --debug, but wait for a debugger to attach before
                   starting
  --debug-connect[=ADDR]
                   Connect to a debugger listening on ADDR (default
                   localhost:5005), such as IntelliJ IDEA's Remote JVM Debug
                   in listen mode
  -h, --help       Show this help

Arguments after -- are passed to the server.

Environment:
  RUN_TASK_JVM_ARGS     Extra JVM options for the server, e.g. "-Xmx4G"
  RUN_TASK_GRADLE_ARGS  Extra arguments for Gradle, e.g. "--offline"
USAGE
}

# Splits $1 like a shell command line, honoring quotes but expanding nothing, and backslash-escapes
# each word for eval. This is how gradlew splits JAVA_OPTS and GRADLE_OPTS, with printf instead of
# xargs' default echo so words like -e stay intact.
split_for_eval() {
  printf '%s\n' "$1" | xargs -n1 printf '%s\n' | sed 's~[^-[:alnum:]+,./:=@_]~\\&~g' | tr '\n' ' '
}

usage_error() {
  echo "$script_name: $1" >&2
  echo "Try '$script_name --help'." >&2
  exit 2
}

case ${1-} in
  dev) task=runDevServer ;;
  server) task=runServer ;;
  bundler) task=runBundler ;;
  paperclip) task=runPaperclip ;;
  -h | --help)
    usage
    exit 0
    ;;
  '') usage_error "no mode given; expected dev, server, bundler or paperclip" ;;
  *) usage_error "unknown mode '$1'; expected dev, server, bundler or paperclip" ;;
esac
shift
export_dir=$root_dir/$server_project/build/run-task/launch/$task
task=:$server_project:$task

prepare=false
no_build=false
debug=
debug_server=y
debug_suspend=n
debug_address=
while [ $# -gt 0 ]; do
  case $1 in
    --prepare) prepare=true ;;
    --no-build) no_build=true ;;
    --debug | --debug=* | --debug-wait | --debug-wait=* | --debug-connect | --debug-connect=*)
      if [ -n "$debug" ]; then
        usage_error "only one of --debug, --debug-wait, and --debug-connect can be given"
      fi
      debug=${1%%=*}
      case $1 in
        --debug-wait*) debug_suspend=y ;;
        --debug-connect*)
          debug_server=n
          debug_suspend=y
          ;;
      esac
      case $1 in
        *=*) debug_address=${1#*=} ;;
        *) debug_address=localhost:5005 ;;
      esac
      port=${debug_address##*:}
      case $port in
        '' | *[!0-9]*) usage_error "invalid debug address '$debug_address'; expected [HOST:]PORT" ;;
      esac
      case $debug_address in
        *:*)
          # The address ends up in a JVM argument, so only allow characters hosts use
          case ${debug_address%:*} in
            '' | *: | *[!A-Za-z0-9._*:%[\]-]*) usage_error "invalid debug address '$debug_address'; expected [HOST:]PORT" ;;
          esac
          ;;
        *) debug_address=localhost:$debug_address ;;
      esac
      ;;
    -h | --help)
      usage
      exit 0
      ;;
    --)
      shift
      break
      ;;
    *) usage_error "unknown option '$1'" ;;
  esac
  shift
done

if $prepare && $no_build; then
  usage_error "--prepare and --no-build can't be combined"
fi
if $prepare && [ -n "$debug" ]; then
  usage_error "$debug only applies when launching, not with --prepare"
fi
if $prepare && [ $# -gt 0 ]; then
  usage_error "server arguments are only accepted when launching"
fi
check_quotes() {
  if ! printf '%s\n' "$2" | xargs -n1 printf '%s\n' >/dev/null 2>&1; then
    usage_error "$1 has an unmatched quote"
  fi
}
check_quotes RUN_TASK_JVM_ARGS "${RUN_TASK_JVM_ARGS-}"
check_quotes RUN_TASK_GRADLE_ARGS "${RUN_TASK_GRADLE_ARGS-}"

if ! $no_build; then
  rm -f "$export_dir/format"
  # Gradle runs as a Windows program under Git Bash/Cygwin, so give it a Windows path
  gradle_export_dir=$export_dir
  if command -v cygpath >/dev/null 2>&1; then
    gradle_export_dir=$(cygpath -w "$export_dir")
  fi
  # In a subshell, so the server arguments in "$@" are kept
  (
    eval "set -- $(split_for_eval "${RUN_TASK_GRADLE_ARGS-}")"
    "$root_dir/gradlew" -p "$root_dir" --console=plain "$task" \
      "-Pxyz.jpenilla.run-task.exportLaunch=$gradle_export_dir" \
      "-Pxyz.jpenilla.run-task.exportLaunchTask=$task" \
      "-Pxyz.jpenilla.run-task.launchFormat=$format" \
      "$@" </dev/null
  )
fi

if [ ! -f "$export_dir/format" ]; then
  if $no_build; then
    echo "$script_name: no launch files in $export_dir; run without --no-build first" >&2
  else
    echo "$script_name: Gradle didn't write launch files to $export_dir; check that the run task wasn't skipped" >&2
  fi
  exit 1
fi
if [ "$(cat "$export_dir/format")" != "$format" ]; then
  echo "$script_name: the launch files in $export_dir use a different format than this script; run without --no-build, or update this script to match run-task's launch script template" >&2
  exit 1
fi

if $prepare; then
  exit 0
fi
jvm_args=${RUN_TASK_JVM_ARGS-}
if [ -n "$debug" ]; then
  # java can only load the debugger agent once, so refuse rather than guess which one was meant
  jdwp_pattern='-agentlib:jdwp|-Xrunjdwp|-agentpath:[^ "]*jdwp'
  existing=
  if grep -Eq -- "$jdwp_pattern" "$export_dir/jvm.args"; then
    existing="the run task's JVM arguments, from its jvmArgs or Gradle's --debug-jvm (remove it, or run without $debug)"
  elif printf '%s\n' "$jvm_args" | grep -Eq -- "$jdwp_pattern"; then
    existing="RUN_TASK_JVM_ARGS (remove it, or run without $debug)"
  elif printf '%s\n' "${JAVA_TOOL_OPTIONS-}" | grep -Eq -- "$jdwp_pattern"; then
    existing="JAVA_TOOL_OPTIONS (unset it, or run without $debug)"
  elif printf '%s\n' "${JDK_JAVA_OPTIONS-}" | grep -Eq -- "$jdwp_pattern"; then
    existing="JDK_JAVA_OPTIONS (unset it, or run without $debug)"
  fi
  if [ -n "$existing" ]; then
    echo "$script_name: can't use $debug, a debugger agent is already configured in $existing" >&2
    exit 1
  fi
  jvm_args="${jvm_args:+$jvm_args }-agentlib:jdwp=transport=dt_socket,server=$debug_server,suspend=$debug_suspend,address=$debug_address"
fi

# The extra JVM arguments go after the run task's own, so they take precedence
exec /bin/sh "$export_dir/launch.sh" "$jvm_args" "$@"
