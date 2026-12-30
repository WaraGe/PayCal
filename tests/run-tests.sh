#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# PayCal v0.3.0 — desktop JVM unit tests (pure-Java core, no Android imports).
set -eu

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"
JAVAC="${JAVAC:-javac}"
JAVA="${JAVA:-java}"
if ! command -v "$JAVAC" >/dev/null 2>&1 && [ -x /workspace/.cache/toolchain/jdk/bin/javac ]; then
  JAVAC=/workspace/.cache/toolchain/jdk/bin/javac
  JAVA=/workspace/.cache/toolchain/jdk/bin/java
fi

echo "== Compiling pure-Java core =="
rm -rf build/test-classes
mkdir -p build/test-classes
"$JAVAC" -encoding UTF-8 --release 8 -nowarn -d build/test-classes \
  src/dev/warage/paycal/Palette.java \
  src/dev/warage/paycal/ThemeMode.java \
  src/dev/warage/paycal/GlassOpacity.java \
  src/dev/warage/paycal/GlassSliderTrack.java \
  src/dev/warage/paycal/UiTokens.java \
  src/dev/warage/paycal/TabBarMath.java \
  src/dev/warage/paycal/NarrowLayout.java \
  src/dev/warage/paycal/FontScale.java \
  src/dev/warage/paycal/IconChoice.java \
  src/dev/warage/paycal/UpdatePopup.java \
  src/dev/warage/paycal/UpdateProgress.java \
  src/dev/warage/paycal/AppFacts.java \
  src/dev/warage/paycal/AppUpdater.java \
  src/dev/warage/paycal/UpdateCheck.java \
  src/dev/warage/paycal/AccordionPrefs.java \
  src/dev/warage/paycal/UpdateHistory.java \
  src/dev/warage/paycal/InstallCheck.java \
  src/dev/warage/paycal/DownloadHistory.java \
  src/dev/warage/paycal/UpdateStorage.java \
  src/dev/warage/paycal/Lang.java \
  src/dev/warage/paycal/SettingsGroups.java \
  src/dev/warage/paycal/PayRules.java \
  src/dev/warage/paycal/Holiday.java \
  src/dev/warage/paycal/Workplace.java \
  src/dev/warage/paycal/Shift.java \
  src/dev/warage/paycal/PayAdjustment.java \
  src/dev/warage/paycal/PayFormula.java \
  src/dev/warage/paycal/PayEstimate.java \
  src/dev/warage/paycal/Severance.java \
  src/dev/warage/paycal/ShiftTemplate.java \
  src/dev/warage/paycal/PayCycle.java \
  src/dev/warage/paycal/PaydayCountdown.java \
  src/dev/warage/paycal/MonthComparison.java \
  src/dev/warage/paycal/GoalProgress.java \
  src/dev/warage/paycal/PaySummaryBadges.java \
  src/dev/warage/paycal/BackupStamp.java \
  src/dev/warage/paycal/ScanStamp.java \
  src/dev/warage/paycal/RestoreDelta.java \
  src/dev/warage/paycal/BreakRule.java \
  src/dev/warage/paycal/ShiftPlanner.java \
  src/dev/warage/paycal/PayPeriod.java \
  src/dev/warage/paycal/WeeklyLimit.java \
  src/dev/warage/paycal/PatternFill.java \
  src/dev/warage/paycal/ScheduleCheck.java \
  src/dev/warage/paycal/ScanIntake.java \
  src/dev/warage/paycal/PayCalculator.java \
  src/dev/warage/paycal/CalendarGrid.java \
  src/dev/warage/paycal/CalendarSwipe.java \
  src/dev/warage/paycal/MonthPicker.java \
  src/dev/warage/paycal/CalendarSummary.java \
  src/dev/warage/paycal/HomeCalendar.java \
  src/dev/warage/paycal/PayWidget.java \
  src/dev/warage/paycal/DialogLayout.java \
  src/dev/warage/paycal/RegularHours.java \
  src/dev/warage/paycal/LeaveEntry.java \
  src/dev/warage/paycal/LeaveBalance.java \
  src/dev/warage/paycal/Payslip.java \
  src/dev/warage/paycal/PayslipImage.java \
  src/dev/warage/paycal/DepositHistory.java \
  src/dev/warage/paycal/DepositLedger.java \
  src/dev/warage/paycal/MoneyInput.java \
  src/dev/warage/paycal/Json.java \
  src/dev/warage/paycal/PayData.java \
  src/dev/warage/paycal/PayStore.java \
  src/dev/warage/paycal/BackupValidator.java \
  src/dev/warage/paycal/PayStats.java \
  src/dev/warage/paycal/RecentMonths.java \
  src/dev/warage/paycal/ShiftSearch.java \
  src/dev/warage/paycal/LivePay.java \
  src/dev/warage/paycal/HolidayPreview.java \
  src/dev/warage/paycal/NetTarget.java \
  src/dev/warage/paycal/DepositInquiry.java \
  src/dev/warage/paycal/PeriodTotals.java \
  src/dev/warage/paycal/TaxCompare.java \
  src/dev/warage/paycal/YearSummary.java \
  src/dev/warage/paycal/SplitPeriodTotals.java \
  src/dev/warage/paycal/MonthCompare.java \
  src/dev/warage/paycal/WeeklyPay.java \
  src/dev/warage/paycal/PayRate.java \
  src/dev/warage/paycal/ScheduleShare.java \
  src/dev/warage/paycal/SingleFlight.java \
  src/dev/warage/paycal/WeeklyAudit.java \
  src/dev/warage/paycal/DocumentParser.java \
  src/dev/warage/paycal/OcrSpec.java \
  src/dev/warage/paycal/OcrMessages.java \
  src/dev/warage/paycal/GeminiOcr.java \
  src/dev/warage/paycal/NumberInput.java \
  src/dev/warage/paycal/DateTimeInput.java \
  src/dev/warage/paycal/PhotoOrientation.java \
  src/dev/warage/paycal/SafePrefs.java \
  tests/dev/warage/paycal/PayCalTest.java

echo "== Running JVM unit tests =="
"$JAVA" -cp build/test-classes dev.warage.paycal.PayCalTest
echo ""
echo "ALL TESTS PASSED"
