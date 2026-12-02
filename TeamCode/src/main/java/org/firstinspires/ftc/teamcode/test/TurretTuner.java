package org.firstinspires.ftc.teamcode.test;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.teamcode.EK10582.EKLinear;
import org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants;
import org.firstinspires.ftc.teamcode.EK10582.subsystem.Turret;

/*
 * Turret Tuner
 *
 * Runs the REAL Turret class (the same one "New Drive" uses), so the turret behaves
 * exactly the same here as it does in a match. The only extra thing this op mode does
 * is let you change kP, kD, kFF, alpha, MAX_POWER, maxDelta and kS from gamepad 1 while the turret is running.
 *
 * BEFORE YOU PRESS START:
 *   1. Put the robot on the start spot: x = 56, y = 8, facing 90 degrees. Start tells the code it is there.
 *   2. Point the turret straight forward. Start sets that as zero.
 *
 * The turret starts in MANUAL. It will NOT aim by itself until you press X on gamepad 1
 * (or left bumper on gamepad 2) to go to SEMIMANUAL or AUTO.
 *
 * Gamepad 1 (driving + tuning) - everything needed to tune can be done from this one gamepad
 *   sticks            drive, same as New Drive
 *   left bumper       slow mode on/off
 *   right bumper      intake
 *   X                 next turret mode (MANUAL -> SEMIMANUAL -> AUTO)
 *   triggers          spin the turret by hand (right trigger one way, left trigger the other)
 *   dpad left/right   pick which number to change
 *   dpad up/down      make that number bigger / smaller by one step
 *   A                 make the step 10 times bigger
 *   B                 make the step 10 times smaller
 *
 * Gamepad 2 (same as New Drive)
 *   left stick x  spin the turret
 *   left bumper   next turret mode
 *   dpad          pick the goal
 *   right bumper  launch wheel
 *   B             reverse intake
 *   X             flower
 *   Y             transfer
 *
 * The numbers you set here stay until the robot is restarted or new code is uploaded.
 * To keep them for good, type them into Turret.java where they are made.
 */
@TeleOp(name="Turret Tuner")
public class TurretTuner extends EKLinear {

    //the numbers this op mode can change, in the order the dpad steps through them
    private final String[] names = {"kP", "kD", "kFF", "alpha", "MAX_POWER", "maxDelta", "kS"};

    //how much one press of dpad up/down changes each number (A and B change these)
    private final double[] steps = {0.005, 0.00005, 0.0002, 0.1, 0.02, 0.02, 0.01};

    //which number is picked right now: 0 = kP, 1 = kD, 2 = kFF, 3 = alpha, 4 = MAX_POWER, 5 = maxDelta, 6 = kS
    private int selected = 0;

    //remembers if X on gamepad 1 was held last loop, so one press only counts once
    private boolean lateX1 = false;

    @Override
    public void runOpMode() {
        //sets up the robot (same as New Drive) and waits here until start is pressed
        waitForStart();

        //if stop was pressed instead of start, do nothing
        if (!opModeIsActive()) return;

        //set the turret encoder to 0, so where the turret points right now is "straight forward"
        robot.spinMotor.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        //let the motor take power again (the line above leaves it stopped)
        robot.spinMotor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);

        //tell the code the robot is on the start spot right now: x = 56, y = 8, facing 90 degrees
        //without this, the code would keep the position saved from the last op mode, and the turret would aim wrong
        robot.turret.follower.setPose(new Pose(56, 8, Math.toRadians(90)));

        //start in MANUAL so the turret does not move until you ask it to
        robot.turret.currentState = SubsystemConstants.TurretStates.MANUAL;
        //clear anything auto-aim remembered from before
        robot.turret.onNoTarget();
        robot.turret.lastPowerCmd = 0;

        while (opModeIsActive()) {

            // ---------------- driving (same as New Drive) ----------------
            robot.mecanumDrive.lx = driverStation.getLeftStickX();
            robot.mecanumDrive.ly = driverStation.getLeftStickY();
            robot.mecanumDrive.rx = driverStation.getRightStickX();

            if (driverStation.getLB1()) {
                if (robot.mecanumDrive.slowMode == 0.5)
                    robot.mecanumDrive.slowMode = 0.8;
                else
                    robot.mecanumDrive.slowMode = 0.5;
            }

            robot.intake.activeIntake = gamepad1.right_bumper;

            // ---------------- gamepad 2 (same as New Drive) ----------------
            robot.intake.reverseIntake = gamepad2.b;
            robot.turret.activeLaunch = gamepad2.right_bumper;

            if (gamepad2.dpad_up) {
                robot.turret.currentTargetGoal = SubsystemConstants.TrackingGoal.REDFRONT;
                robot.turret.onNoTarget();
            }
            else if (gamepad2.dpad_down) {
                robot.turret.currentTargetGoal = SubsystemConstants.TrackingGoal.REDBACK;
                robot.turret.onNoTarget();
            }
            else if (gamepad2.dpad_left) {
                robot.turret.currentTargetGoal = SubsystemConstants.TrackingGoal.BLUEBACK;
                robot.turret.onNoTarget();
            }
            else if (gamepad2.dpad_right) {
                robot.turret.currentTargetGoal = SubsystemConstants.TrackingGoal.BLUEFRONT;
                robot.turret.onNoTarget();
            }

            if (driverStation.getX2()) {
                robot.flower.cycleState();
            }

            robot.transfer.activeTransfer = gamepad2.y;

            // ---------------- turret mode and spin (either gamepad) ----------------

            //true only on the loop where X on gamepad 1 goes from not pressed to pressed
            boolean x1Pressed = gamepad1.x && !lateX1;
            lateX1 = gamepad1.x;

            //next turret mode: left bumper on gamepad 2 (same as New Drive) or X on gamepad 1
            //both are read into variables first so each button's "pressed" check runs every loop
            boolean lb2Pressed = driverStation.getLB2();
            if (lb2Pressed || x1Pressed) {
                robot.turret.cycleState();
            }

            //spin: gamepad 2 left stick (same as New Drive) plus gamepad 1 triggers
            double turretInput = gamepad2.left_stick_x + gamepad1.right_trigger - gamepad1.left_trigger;
            //keep it between -1 and 1 in case both gamepads push at once
            turretInput = Range.clip(turretInput, -1, 1);
            robot.turret.turretRotationInput = turretInput;

            // ---------------- tuning (gamepad 1) ----------------

            //dpad right: pick the next number. After the last one it goes back to the first
            if (driverStation.getDPADRIGHT1()) {
                selected = (selected + 1) % names.length;
            }
            //dpad left: pick the number before. Before the first one it goes to the last
            if (driverStation.getDPADLEFT1()) {
                selected = (selected + names.length - 1) % names.length;
            }

            //A: make the step 10 times bigger (but never more than 1)
            if (driverStation.getA1()) {
                steps[selected] = Math.min(steps[selected] * 10, 1);
            }
            //B: make the step 10 times smaller (but never less than 0.0000001)
            if (driverStation.getB1()) {
                steps[selected] = Math.max(steps[selected] / 10, 0.0000001);
            }

            //dpad up: make the picked number bigger by one step
            if (driverStation.getDPADUP1()) {
                setValue(selected, getValue(selected) + steps[selected]);
            }
            //dpad down: make the picked number smaller by one step
            if (driverStation.getDPADDOWN1()) {
                setValue(selected, getValue(selected) - steps[selected]);
            }

            // ---------------- telemetry ----------------
            //these have to be added before robot.update(), because robot.update() sends the screen
            allTelemetry.addData("TURRET MODE", robot.turret.currentState);
            allTelemetry.addData("Turret stick input", "%.2f", turretInput);
            allTelemetry.addData("CHANGING", names[selected]);
            allTelemetry.addData("Step", "%.7f", steps[selected]);
            //one line for each number, showing its value right now
            for (int i = 0; i < names.length; i++) {
                allTelemetry.addData(names[i] + " now", "%.7f", getValue(i));
            }

            //runs every subsystem, including the real turret, and sends telemetry
            robot.update();
        }
    }

    //reads the number that goes with a spot in the list
    private double getValue(int index) {
        switch (index) {
            case 0:
                return Turret.kP;
            case 1:
                return Turret.kD;
            case 2:
                return Turret.kFF;
            case 3:
                return Turret.alpha;
            case 4:
                return Turret.MAX_POWER;
            case 5:
                return Turret.maxDelta;
            default:
                return Turret.kS;
        }
    }

    //writes a new number into the real Turret class, which reads it again every loop
    private void setValue(int index, double value) {
        switch (index) {
            case 0:
                //never below 0. A negative one would push the turret AWAY from the goal
                Turret.kP = Math.max(value, 0);
                break;
            case 1:
                Turret.kD = Math.max(value, 0);
                break;
            case 2:
                Turret.kFF = Math.max(value, 0);
                break;
            case 3:
                //alpha has to stay between 0.01 and 1. At 0 the turret would never react at all
                Turret.alpha = Range.clip(value, 0.01, 1);
                break;
            case 4:
                //MAX_POWER is a motor power, so it has to stay between 0 and 1
                Turret.MAX_POWER = Range.clip(value, 0, 1);
                break;
            case 5:
                //maxDelta has to stay above 0. At 0 the power could never change, so the turret could never start or stop
                Turret.maxDelta = Range.clip(value, 0.005, 1);
                break;
            default:
                //kS is a small extra push to beat friction. Keep it between 0 and 0.3
                Turret.kS = Range.clip(value, 0, 0.3);
                break;
        }
    }
}
