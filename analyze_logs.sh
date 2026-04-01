#!/usr/bin/env bash
# CI Log Analysis Script
# Scans build, lint, and test logs for known failure patterns
# and prints a structured summary so developers don't have to
# read through raw output.

set -euo pipefail

RED='\033[0;31m'
YELLOW='\033[1;33m'
CYAN='\033[0;36m'
GREEN='\033[0;32m'
BOLD='\033[1m'
NC='\033[0m'

REPORT_FILE="log_analysis_report.txt"
FOUND_ISSUES=0

declare -a ISSUE_SUMMARIES=()
declare -a FAILED_TEST_LINES=()

add_issue() {
  local severity="$1"
  local category="$2"
  local message="$3"
  ISSUE_SUMMARIES+=("[$severity] ($category) $message")
  FOUND_ISSUES=$((FOUND_ISSUES + 1))
}

print_header() {
  echo ""
  echo -e "${BOLD}========================================${NC}"
  echo -e "${BOLD}       CI LOG ANALYSIS REPORT           ${NC}"
  echo -e "${BOLD}========================================${NC}"
  echo -e "  Pipeline : ${CI_PIPELINE_ID:-local}"
  echo -e "  Job      : ${CI_JOB_NAME:-local}"
  echo -e "  Branch   : ${CI_COMMIT_REF_NAME:-$(git branch --show-current 2>/dev/null || echo 'unknown')}"
  echo -e "  Date     : $(date '+%Y-%m-%d %H:%M:%S')"
  echo -e "${BOLD}========================================${NC}"
  echo ""
}

# ── 1. Analyze Gradle / Build Logs ──────────────────────────────

analyze_build_logs() {
  echo -e "${CYAN}[1/4] Analyzing build output...${NC}"

  local combined=""
  for log_file in build.log lint.log test.log; do
    if [ -f "$log_file" ]; then
      combined="${combined}$(cat "$log_file")"$'\n'
    fi
  done

  if [ -z "$combined" ]; then
    echo -e "  ${YELLOW}No build log files found. Skipping.${NC}"
    return
  fi

  local found_errors=0

  # Out of memory
  if echo "$combined" | grep -qiE "java.lang.OutOfMemoryError|GC overhead limit exceeded|Metaspace"; then
    add_issue "CRITICAL" "Build/OOM" "Out of memory during build. Increase Gradle JVM heap in GRADLE_OPTS."
    found_errors=1
  fi

  # Compilation errors (javac "error:", Kotlin "e: file://", and Gradle failure)
  local compile_errors
  compile_errors=$(echo "$combined" | grep -cE "error:.*\.(kt|java)|^e: file://|FAILURE: Build failed|BUILD FAILED" || true)
  if [ "$compile_errors" -gt 0 ]; then
    add_issue "ERROR" "Build/Compile" "Compilation or build failure detected."
    echo "$combined" | grep -E "error:.*\.(kt|java)|^e: file://|FAILURE: Build failed|BUILD FAILED" | head -5 | while read -r line; do
      echo -e "    ${RED}→ $line${NC}"
    done
    found_errors=1
  fi

  # Dependency resolution failures
  if echo "$combined" | grep -qiE "Could not resolve|Could not find|Failed to resolve"; then
    add_issue "ERROR" "Build/Dependencies" "Dependency resolution failed. Check repositories and version catalogs."
    echo "$combined" | grep -iE "Could not resolve|Could not find" | head -3 | while read -r line; do
      echo -e "    ${RED}→ $line${NC}"
    done
    found_errors=1
  fi

  # SDK / toolchain issues
  if echo "$combined" | grep -qiE "SDK location not found|failed to find target|Build Tools.*not found"; then
    add_issue "ERROR" "Build/SDK" "Android SDK or Build Tools not found. Verify ANDROID_HOME and SDK versions."
    found_errors=1
  fi

  # Task-specific failures (catches ktlint, lint, test task failures)
  local task_failures
  task_failures=$(echo "$combined" | grep -E "^> Task .*FAILED$" || true)
  if [ -n "$task_failures" ]; then
    local task_count
    task_count=$(echo "$task_failures" | wc -l | tr -d ' ')
    add_issue "ERROR" "Build/TaskFailure" "$task_count Gradle task(s) failed."
    echo "$task_failures" | head -5 | while read -r line; do
      echo -e "    ${RED}→ $line${NC}"
    done
    found_errors=1
  fi

  if [ "$found_errors" -eq 0 ]; then
    echo -e "  ${GREEN}No build errors detected.${NC}"
  fi
}

# ── 2. Analyze Lint Logs ────────────────────────────────────────

analyze_lint_logs() {
  echo -e "${CYAN}[2/4] Analyzing lint output...${NC}"

  local lint_report="app/build/reports/lint-results-playProdDebug.html"
  local ktlint_dir="app/build/reports/ktlint/"

  if [ -f "$lint_report" ]; then
    local lint_errors
    lint_errors=$(grep -oi "error" "$lint_report" 2>/dev/null | wc -l | tr -d ' ' || echo "0")
    local lint_warnings
    lint_warnings=$(grep -oi "warning" "$lint_report" 2>/dev/null | wc -l | tr -d ' ' || echo "0")

    if [ "$lint_errors" -gt 0 ]; then
      add_issue "ERROR" "Lint/Android" "$lint_errors Android lint error(s). See lint-results-playProdDebug.html artifact."
    fi
    if [ "$lint_warnings" -gt 10 ]; then
      add_issue "WARNING" "Lint/Android" "$lint_warnings Android lint warnings. Consider reviewing."
    fi
    if [ "$lint_errors" -eq 0 ]; then
      echo -e "  ${GREEN}No critical lint errors.${NC}"
    fi
  else
    echo -e "  ${YELLOW}No Android lint report found. Skipping.${NC}"
  fi

  local ktlint_found=0

  # Check ktlint .txt report files for violations (most reliable source)
  if [ -d "$ktlint_dir" ]; then
    local txt_violations
    txt_violations=$(find "$ktlint_dir" -name "*.txt" -exec cat {} + 2>/dev/null | grep -cE "\.kt:[0-9]+:[0-9]+" || echo "0")
    if [ "$txt_violations" -gt 0 ]; then
      ktlint_found=1
      add_issue "ERROR" "Lint/ktlint" "$txt_violations ktlint violation(s). Run ./gradlew ktlintFormat to auto-fix."
      find "$ktlint_dir" -name "*.txt" -exec cat {} + 2>/dev/null | grep -E "\.kt:[0-9]+:[0-9]+" | head -10 | while read -r line; do
        echo -e "    ${RED}→ $line${NC}"
      done
    fi

    # Also check XML reports (checkstyle format)
    if [ "$ktlint_found" -eq 0 ]; then
      local xml_violations
      xml_violations=$(find "$ktlint_dir" -name "*.xml" -exec cat {} + 2>/dev/null | grep -c "<error " || echo "0")
      if [ "$xml_violations" -gt 0 ]; then
        ktlint_found=1
        add_issue "ERROR" "Lint/ktlint" "$xml_violations ktlint violation(s). Run ./gradlew ktlintFormat to auto-fix."
      fi
    fi
  fi

  # Fallback: parse lint.log for ktlint violations (exclude Kotlin compiler warnings)
  if [ "$ktlint_found" -eq 0 ] && [ -f "lint.log" ]; then
    local log_violations
    log_violations=$(grep -E "\.kt:[0-9]+:[0-9]+ " "lint.log" 2>/dev/null | grep -cvE "^w: " || echo "0")
    if [ "$log_violations" -gt 0 ]; then
      ktlint_found=1
      add_issue "ERROR" "Lint/ktlint" "$log_violations ktlint violation(s) found in lint.log. Run ./gradlew ktlintFormat to auto-fix."
      grep -E "\.kt:[0-9]+:[0-9]+ " "lint.log" 2>/dev/null | grep -vE "^w: " | head -10 | while read -r line; do
        echo -e "    ${RED}→ $line${NC}"
      done
    fi
  fi

  if [ "$ktlint_found" -eq 0 ]; then
    if [ -d "$ktlint_dir" ] || [ -f "lint.log" ]; then
      echo -e "  ${GREEN}No ktlint violations.${NC}"
    else
      echo -e "  ${YELLOW}No ktlint reports found. Skipping.${NC}"
    fi
  fi
}

# ── 3. Analyze Test Logs ────────────────────────────────────────

analyze_test_logs() {
  echo -e "${CYAN}[3/4] Analyzing test results...${NC}"

  local test_results_dir="app/build/test-results/testPlayProdDebugUnitTest"
  local test_report_dir="app/build/reports/tests/testPlayProdDebugUnitTest"

  if [ -d "$test_results_dir" ]; then
    local total_tests=0
    local total_failures=0
    local total_errors=0
    local total_skipped=0

    for xml in "$test_results_dir"/*.xml; do
      [ -f "$xml" ] || continue

      local tests failures errors skipped
      tests=$(grep -oE 'tests="[0-9]+"' "$xml" | head -1 | grep -oE '[0-9]+' || echo "0")
      failures=$(grep -oE 'failures="[0-9]+"' "$xml" | head -1 | grep -oE '[0-9]+' || echo "0")
      errors=$(grep -oE 'errors="[0-9]+"' "$xml" | head -1 | grep -oE '[0-9]+' || echo "0")
      skipped=$(grep -oE 'skipped="[0-9]+"' "$xml" | head -1 | grep -oE '[0-9]+' || echo "0")

      total_tests=$((total_tests + tests))
      total_failures=$((total_failures + failures))
      total_errors=$((total_errors + errors))
      total_skipped=$((total_skipped + skipped))
    done

    echo -e "  Tests: ${BOLD}$total_tests${NC}  |  Passed: ${GREEN}$((total_tests - total_failures - total_errors - total_skipped))${NC}  |  Failed: ${RED}$total_failures${NC}  |  Errors: ${RED}$total_errors${NC}  |  Skipped: ${YELLOW}$total_skipped${NC}"

    if [ "$total_failures" -gt 0 ] || [ "$total_errors" -gt 0 ]; then
      add_issue "ERROR" "Test/Failures" "$total_failures failure(s), $total_errors error(s) out of $total_tests tests."

      echo -e "\n  ${RED}Failed tests:${NC}"
      for xml in "$test_results_dir"/*.xml; do
        [ -f "$xml" ] || continue

        while IFS='|' read -r tc_class tc_name tc_msg; do
          local display_name="${tc_class}.${tc_name}"
          local display_msg="${tc_msg:-test failed}"
          echo -e "    ${RED}✗${NC} $display_name"
          echo -e "      ${YELLOW}→ $display_msg${NC}"
          FAILED_TEST_LINES+=("  ✗ $display_name")
          FAILED_TEST_LINES+=("    → $display_msg")
        done < <(awk '
          /<testcase / {
            cn = ""; tn = ""
            match($0, /classname="[^"]*"/)
            if (RSTART) { cn = substr($0, RSTART+11, RLENGTH-12) }
            match($0, / name="[^"]*"/)
            if (RSTART) { tn = substr($0, RSTART+7, RLENGTH-8) }
            current_class = cn
            current_name = tn
            in_testcase = 1
          }
          /<failure/ && in_testcase {
            msg = ""
            match($0, /message="[^"]*"/)
            if (RSTART) { msg = substr($0, RSTART+9, RLENGTH-10) }
            print current_class "|" current_name "|" msg
            in_testcase = 0
          }
          /<\/testcase/ { in_testcase = 0 }
        ' "$xml" 2>/dev/null)
      done
    else
      echo -e "  ${GREEN}All tests passed.${NC}"
    fi
  else
    echo -e "  ${YELLOW}No test result XMLs found. Skipping.${NC}"
  fi

  # Check for JaCoCo coverage report
  local jacoco_report="app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml"
  if [ -f "$jacoco_report" ]; then
    echo -e "\n  ${CYAN}JaCoCo coverage report found.${NC}"
    local missed covered
    missed=$(grep -oE 'type="INSTRUCTION" missed="[0-9]+"' "$jacoco_report" | head -1 | grep -oE '[0-9]+' | tail -1 | tr -d '[:space:]' || echo "0")
    covered=$(grep -oE 'type="INSTRUCTION"[^/]*covered="[0-9]+"' "$jacoco_report" | head -1 | grep -oE '[0-9]+' | tail -1 | tr -d '[:space:]' || echo "0")
    missed=${missed:-0}
    covered=${covered:-0}
    if [ "$((missed + covered))" -gt 0 ]; then
      local pct=$((covered * 100 / (missed + covered)))
      echo -e "  Instruction coverage: ${BOLD}${pct}%${NC}"
      if [ "$pct" -lt 30 ]; then
        add_issue "WARNING" "Test/Coverage" "Instruction coverage is ${pct}%. Consider adding more tests."
      fi
    fi
  fi
}

# ── 4. Analyze General CI Environment ───────────────────────────

analyze_environment() {
  echo -e "${CYAN}[4/4] Checking CI environment...${NC}"

  if [ -n "${CI:-}" ]; then
    if [ -z "${ANDROID_HOME:-}" ]; then
      add_issue "ERROR" "Env/SDK" "ANDROID_HOME is not set."
    fi

    local disk_usage
    disk_usage=$(df -h . | awk 'NR==2 {print $5}' | tr -d '%' || echo "0")
    if [ "$disk_usage" -gt 90 ]; then
      add_issue "WARNING" "Env/Disk" "Disk usage is at ${disk_usage}%. Runner may run out of space."
    fi

    local mem_available
    mem_available=$(free -m 2>/dev/null | awk '/Mem:/ {print $7}' || echo "0")
    if [ "$mem_available" -gt 0 ] && [ "$mem_available" -lt 1024 ]; then
      add_issue "WARNING" "Env/Memory" "Only ${mem_available}MB of memory available. OOM risk for Gradle builds."
    fi
  fi

  echo -e "  ${GREEN}Environment checks complete.${NC}"
}

# ── Print Summary ───────────────────────────────────────────────

print_summary() {
  echo ""
  echo -e "${BOLD}────────────────────────────────────────${NC}"
  echo -e "${BOLD}  SUMMARY: ${FOUND_ISSUES} issue(s) found${NC}"
  echo -e "${BOLD}────────────────────────────────────────${NC}"

  if [ "$FOUND_ISSUES" -eq 0 ]; then
    echo -e "  ${GREEN}No issues detected. Pipeline looks healthy.${NC}"
  else
    for issue in "${ISSUE_SUMMARIES[@]+"${ISSUE_SUMMARIES[@]}"}"; do
      case "$issue" in
        *CRITICAL*) echo -e "  ${RED}${issue}${NC}" ;;
        *ERROR*)    echo -e "  ${RED}${issue}${NC}" ;;
        *WARNING*)  echo -e "  ${YELLOW}${issue}${NC}" ;;
        *)          echo -e "  ${issue}" ;;
      esac
    done
  fi

  echo ""

  # Write plain-text report file
  {
    echo "CI Log Analysis Report"
    echo "======================"
    echo "Pipeline : ${CI_PIPELINE_ID:-local}"
    echo "Job      : ${CI_JOB_NAME:-local}"
    echo "Branch   : ${CI_COMMIT_REF_NAME:-$(git branch --show-current 2>/dev/null || echo 'unknown')}"
    echo "Date     : $(date '+%Y-%m-%d %H:%M:%S')"
    echo ""
    echo "Issues found: $FOUND_ISSUES"
    echo ""
    for issue in "${ISSUE_SUMMARIES[@]+"${ISSUE_SUMMARIES[@]}"}"; do
      echo "  $issue"
    done

    if [ ${#FAILED_TEST_LINES[@]} -gt 0 ]; then
      echo ""
      echo "Failed tests:"
      echo "────────────────────────────────────────"
      for line in "${FAILED_TEST_LINES[@]}"; do
        echo "$line"
      done
    fi
  } > "$REPORT_FILE"

  echo -e "Report saved to ${BOLD}${REPORT_FILE}${NC}"
}

# ── Main ────────────────────────────────────────────────────────

main() {
  print_header

  analyze_build_logs
  echo ""
  analyze_lint_logs
  echo ""
  analyze_test_logs
  echo ""
  analyze_environment

  print_summary

  if [ "$FOUND_ISSUES" -gt 0 ]; then
    exit 1
  fi
}

main "$@"
