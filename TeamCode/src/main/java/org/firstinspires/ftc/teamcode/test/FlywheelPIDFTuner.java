package org.firstinspires.ftc.teamcode.test;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.EK10582.subsystem.Turret;
import org.firstinspires.ftc.teamcode.EK10582.teleop.DriverStation;

/*
 * Flywheel PIDF Tuner
 *
 * Tunes P, I, D and F for the launch wheel (launchMotor) so it gets to the wanted speed as fast as it can.
 * It changes the SAME numbers the match code uses (Turret.P, Turret.I, Turret.D, Turret.F).
 * Only the launch wheel moves in this op mode. Nothing else on the robot runs.
 *
 * Like in a match, the wheel spins at the idle speed (Turret.launch_idlev) whenever it is not launching.
 * It starts spinning as soon as you press start. To stop it, stop the op mode.
 * All times are measured from idle speed to the target, because that is what happens in a match.
 * (To test from a full stop instead, set launch_idlev to 0 on FTC Dashboard.)
 *
 * SAFETY: keep hands, hair and loose things away from the wheel. Use a fully charged battery.
 *
 * Gamepad 1
 *   Y                 launch on / off (on = go to the target velocity, off = back to idle speed)
 *   hold left bumper  top speed test: full power while held (only works when launch is off)
 *   X                 use the "Suggested F" from the top speed test as F
 *   dpad left/right   pick which number to change (P, I, D, F, target velocity)
 *   dpad up/down      make that number bigger / smaller by one step
 *   A                 make the step 10 times bigger
 *   B                 make the step 10 times smaller
 *
 * HOW TO TUNE (do the steps in this order)
 *   1. Top speed test: with the wheel at idle speed, hold left bumper for at least 3 seconds.
 *      While holding, read the battery voltage on the Driver Station screen and write it down. Then let go.
 *      The screen now shows "Top speed", "Suggested F" and "Best possible time".
 *      "Best possible time" is how long full power took to go from idle to the target. No tuning can beat it.
 *   2. Press X. This sets F to the suggested F.
 *   3. Wait until the wheel is back at idle speed. Press Y. Read "Spin-up time". Press Y again to go back to idle.
 *   4. Pick P with the dpad and press dpad up to make it bigger. Do step 3 again.
 *      Keep doing this. "Spin-up time" should get smaller and closer to "Best possible time".
 *   5. Stop making P bigger when one of these happens, then go back one step:
 *        - "Spin-up time" stops getting smaller
 *        - "Overshoot" is bigger than about 40
 *        - "Real velocity" keeps jumping up and down around the target, or the wheel buzzes
 *   6. Only if "Overshoot" is still too big: make D a little bigger.
 *   7. Leave I at 0, unless "Real velocity" stays below the target and never gets there.
 *      Then make I a very small bit bigger.
 *   8. Write down P, I, D and F from the screen and type them into Turret.java where they are made
 *      (the line that starts with "public static double P ="). They are lost when the robot restarts.
 *      Also type the battery voltage from step 1 into NOMINAL_VOLTAGE in Turret.java.
 *
 * The wheel can never get to speed truly instantly, because it has weight and the motor has a limit.
 * The goal is to get "Spin-up time" close to "Best possible time" without overshoot.
 */
@Config
@TeleOp(name="Flywheel PIDF Tuner")
public class FlywheelPIDFTuner extends LinearOpMode {

    //the speed the wheel should go to when it is on, in encoder ticks per second (same unit the match code uses)
    public static double targetVelocity = 950;

    //the target the hub is given right now. It ramps from idle speed up to targetVelocity, like in a match
    private double currentRampedVelocity = 0;
    private final ElapsedTime loopTimer = new ElapsedTime();


    //how close the real speed has to be to the target to count as "there", in ticks per second
    public static double readyTolerance = 40;

    //the three things the wheel can be doing
    private enum Mode { OFF, ON, TOP_SPEED_TEST }

    //the numbers this op mode can change, in the order the dpad steps through them
    private final String[] names = {"P", "I", "D", "F", "target velocity"};

    //how much one press of dpad up/down changes each number (A and B change these)
    private final double[] steps = {1, 0.1, 0.1, 0.1, 50};

    //which number is picked right now: 0 = P, 1 = I, 2 = D, 3 = F, 4 = target velocity
    private int selected = 0;

    //remember if Y and X were held last loop, so one press only counts once
    private boolean lateY = false;
    private boolean lateX = false;

    @Override
    public void runOpMode() {
        //sends every telemetry line to both the driver station and FTC Dashboard (for graphs)
        Telemetry allTelemetry = new MultipleTelemetry(FtcDashboard.getInstance().getTelemetry(), telemetry);

        //reads the dpad, A and B so that one press only counts once
        DriverStation driverStation = new DriverStation(gamepad1, gamepad2);

        //get the launch wheel motor, using the same name as Robot.java
        DcMotorEx launchMotor = hardwareMap.get(DcMotorEx.class, "launchMotor");
        //same direction as Robot.java, so positive velocity means the same thing as in a match
        launchMotor.setDirection(DcMotorSimple.Direction.FORWARD);
        //same as Turret.java: brake when no power is asked for
        launchMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        //this mode lets the hub hold a velocity using P, I, D and F
        launchMotor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);

        //the P, I, D, F that were last sent to the motor. NaN means "nothing sent yet"
        double sentP = Double.NaN, sentI = Double.NaN, sentD = Double.NaN, sentF = Double.NaN;

        //true when Y has turned the wheel on
        boolean flywheelOn = false;
        //what the wheel was doing last loop, so we can tell when it changes
        Mode lastMode = Mode.OFF;

        //counts seconds since the wheel was turned on or the top speed test began
        ElapsedTime timer = new ElapsedTime();

        //results of the last time the wheel was turned on with Y
        boolean reachedTarget = false;  //has the wheel gotten to the target yet
        double spinUpTime = 0;          //seconds it took to get to the target
        double highestVelocity = 0;     //fastest speed seen since it was turned on

        //results of the last top speed test
        double topSpeed = 0;            //fastest speed seen at full power
        boolean testLongEnough = false; //was the bumper held for at least 3 seconds
        boolean bestReached = false;    //did full power get to the target
        double bestTime = 0;            //seconds full power took to get to the target
        double bestTimeTarget = 0;      //the target that bestTime was measured for

        telemetry.addData("Ready", "press start. Keep hands away from the wheel");
        telemetry.update();

        waitForStart();

        loopTimer.reset();

        while (opModeIsActive()) {

            // ---------------- loop timing for slew rate limiter ----------------
            double dt = loopTimer.seconds();
            loopTimer.reset();
            dt = Math.max(dt, 1e-3);

            // ---------------- buttons ----------------

            //true only on the loop where Y goes from not pressed to pressed
            boolean yPressed = gamepad1.y && !lateY;
            lateY = gamepad1.y;
            //same thing for X
            boolean xPressed = gamepad1.x && !lateX;
            lateX = gamepad1.x;

            //Y flips the wheel between on and off
            if (yPressed) {
                flywheelOn = !flywheelOn;
            }

            //work out what the wheel should be doing this loop
            Mode mode;
            if (flywheelOn) {
                mode = Mode.ON;
            } else if (gamepad1.left_bumper) {
                //the top speed test only runs while the bumper is held and the wheel is off
                mode = Mode.TOP_SPEED_TEST;
            } else {
                mode = Mode.OFF;
            }

            //X: use the suggested F, but only if the wheel is off and the test was held long enough
            if (xPressed && mode == Mode.OFF && testLongEnough && topSpeed > 0) {
                //32767 is the number the hub uses for "full power", so full power / top speed = F
                Turret.F = 32767.0 / topSpeed;
            }

            //dpad right: pick the next number. After the last one it goes back to the first
            if (driverStation.getDPADRIGHT1()) {
                selected = (selected + 1) % names.length;
            }
            //dpad left: pick the number before. Before the first one it goes to the last
            if (driverStation.getDPADLEFT1()) {
                selected = (selected + names.length - 1) % names.length;
            }

            //A: make the step 10 times bigger (but never more than 100)
            if (driverStation.getA1()) {
                steps[selected] = Math.min(steps[selected] * 10, 100);
            }
            //B: make the step 10 times smaller (but never less than 0.001)
            if (driverStation.getB1()) {
                steps[selected] = Math.max(steps[selected] / 10, 0.001);
            }

            //dpad up: make the picked number bigger by one step
            if (driverStation.getDPADUP1()) {
                setValue(selected, getValue(selected) + steps[selected]);
            }
            //dpad down: make the picked number smaller by one step
            if (driverStation.getDPADDOWN1()) {
                setValue(selected, getValue(selected) - steps[selected]);
            }

            // ---------------- send P, I, D, F to the motor ----------------

            //only send them when one has changed, because sending every loop would slow the loop down
            if (Turret.P != sentP || Turret.I != sentI || Turret.D != sentD || Turret.F != sentF) {
                launchMotor.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER,
                        new PIDFCoefficients(Turret.P, Turret.I, Turret.D, Turret.F));
                //remember what was sent
                sentP = Turret.P;
                sentI = Turret.I;
                sentD = Turret.D;
                sentF = Turret.F;
            }

            // ---------------- run the wheel ----------------

            //how fast the wheel is really spinning right now, in ticks per second
            double velocity = launchMotor.getVelocity();

            //this part runs once, on the loop where the wheel changes what it is doing
            if (mode != lastMode) {
                if (mode == Mode.ON) {
                    //the hub controls the speed using P, I, D, F
                    launchMotor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
                    //start counting the spin-up time from zero and forget the old results
                    timer.reset();
                    reachedTarget = false;
                    highestVelocity = 0;
                } else if (mode == Mode.TOP_SPEED_TEST) {
                    //plain power with no speed control, so we see what the motor can really do
                    launchMotor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
                    //start counting from zero and forget the old results
                    timer.reset();
                    topSpeed = 0;
                    testLongEnough = false;
                    bestReached = false;
                    bestTimeTarget = targetVelocity;
                } else {
                    //back to the mode the match code uses
                    launchMotor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
                }
            }
            lastMode = mode;

            if (mode == Mode.ON) {
                // Slew rate limit the target velocity, using the same ramp as the match code (Turret.limitLaunchVelocity)
                double maxDelta = Turret.launchSlewRate * 2 * dt;
                if (currentRampedVelocity < targetVelocity) {
                    currentRampedVelocity = Math.min(currentRampedVelocity + maxDelta, targetVelocity);
                } else if (currentRampedVelocity > targetVelocity) {
                    currentRampedVelocity = Math.max(currentRampedVelocity - maxDelta, targetVelocity);
                }

                //ask the hub to hold the ramped target velocity
                launchMotor.setVelocity(currentRampedVelocity);

                //the first time the speed is close enough to the target, save how long it took
                if (!reachedTarget && Math.abs(targetVelocity - velocity) <= readyTolerance) {
                    reachedTarget = true;
                    spinUpTime = timer.seconds();
                }
                //keep the fastest speed seen, to work out overshoot
                highestVelocity = Math.max(highestVelocity, velocity);

            } else if (mode == Mode.TOP_SPEED_TEST) {
                currentRampedVelocity = 0;
                //full power
                launchMotor.setPower(1);

                //keep the fastest speed seen
                topSpeed = Math.max(topSpeed, velocity);
                //the test only counts once it has run for 3 seconds, so the wheel has time to reach top speed
                if (timer.seconds() >= 3) {
                    testLongEnough = true;
                }
                //the first time full power gets to the target, save how long it took
                if (!bestReached && velocity >= bestTimeTarget - readyTolerance) {
                    bestReached = true;
                    bestTime = timer.seconds();
                }

            } else {
                //not launching: the ramp will start from idle speed when Y is pressed
                currentRampedVelocity = Turret.launch_idlev;
                //hold the idle speed, same as the match code does when it is not launching
                launchMotor.setVelocity(Turret.launch_idlev);
            }

            // ---------------- telemetry ----------------

            allTelemetry.addData("WHEEL", mode);
            //shows the idle speed as the target when not launching, so a Dashboard graph shows a clear step from idle
            allTelemetry.addData("Target velocity", mode == Mode.ON ? targetVelocity : Turret.launch_idlev);
            allTelemetry.addData("Ramped target velocity", mode == Mode.ON ? currentRampedVelocity : Turret.launch_idlev);

            if (mode == Mode.ON) {
                //how far the real speed is from the target right now
                allTelemetry.addData("Error", targetVelocity - velocity);
            }

            //results from the last time Y turned the wheel on
            if (reachedTarget) {
                allTelemetry.addData("Spin-up time (sec)", "%.2f", spinUpTime);
            } else {
                allTelemetry.addData("Spin-up time (sec)", "not at target yet");
            }
            //overshoot = how far past the target the wheel went. 0 if it never went past
            allTelemetry.addData("Overshoot", "%.0f", Math.max(highestVelocity - targetVelocity, 0));

            //results from the last top speed test
            if (mode == Mode.TOP_SPEED_TEST && !testLongEnough) {
                allTelemetry.addData("Top speed test", "keep holding... %.1f of 3 sec", timer.seconds());
            }
            allTelemetry.addData("Top speed", "%.0f", topSpeed);
            if (testLongEnough && topSpeed > 0) {
                allTelemetry.addData("Suggested F (press X to use)", "%.3f", 32767.0 / topSpeed);
            } else {
                allTelemetry.addData("Suggested F", "hold left bumper 3 sec first");
            }
            if (bestReached) {
                allTelemetry.addData("Best possible time (sec)", "%.2f to reach %.0f", bestTime, bestTimeTarget);
            } else {
                allTelemetry.addData("Best possible time (sec)", "run the top speed test first");
            }

            //which number the dpad is changing, and by how much
            allTelemetry.addData("CHANGING", names[selected]);
            allTelemetry.addData("Step", "%.3f", steps[selected]);
            //one line for each number, showing its value right now
            for (int i = 0; i < names.length; i++) {
                allTelemetry.addData(names[i] + " now", "%.3f", getValue(i));
            }

            allTelemetry.update();
        }

        //op mode is ending: stop the wheel
        launchMotor.setPower(0);
    }

    //reads the number that goes with a spot in the list
    private double getValue(int index) {
        switch (index) {
            case 0:
                return Turret.P;
            case 1:
                return Turret.I;
            case 2:
                return Turret.D;
            case 3:
                return Turret.F;
            default:
                return targetVelocity;
        }
    }

    //writes a new number. P, I, D, F go into the real Turret class, which the match code reads
    private void setValue(int index, double value) {
        switch (index) {
            case 0:
                //never below 0. A negative P would push the wheel AWAY from the target speed
                Turret.P = Math.max(value, 0);
                break;
            case 1:
                Turret.I = Math.max(value, 0);
                break;
            case 2:
                Turret.D = Math.max(value, 0);
                break;
            case 3:
                Turret.F = Math.max(value, 0);
                break;
            default:
                //the target stays between 0 and the fastest speed the match code is allowed to ask for
                targetVelocity = Range.clip(value, 0, Turret.launch_maxv);
                break;
        }
    }
}
