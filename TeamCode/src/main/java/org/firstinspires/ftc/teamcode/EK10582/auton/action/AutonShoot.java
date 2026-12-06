package org.firstinspires.ftc.teamcode.EK10582.auton.action;


import com.acmerobotics.dashboard.config.Config;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.EK10582.subsystem.Robot;
import org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants;
import org.firstinspires.ftc.teamcode.EK10582.subsystem.Turret;


/*
 * Shoots the balls in autonomous at one hive.
 * Say which hive when you make it, like this: new AutonShoot(TrackingGoal.REDFRONT)
 *
 *   0. start:   the hive is noted, but nothing uses it for the shot any more: the flywheel speed is
 *               always LAUNCH_VELOCITY (1480), and the turret does NOT move (it stays locked in place
 *               for the whole autonomous).
 *   1. SPIN_UP: the flywheel speeds up to 1480. The intake and the transfer servo stay off.
 *   2. FEED:    once the flywheel has stayed at speed for a moment (AT_SPEED_HOLD_MS), the transfer
 *               servo and the intake both turn on, which pushes the balls into the flywheel.
 *   3. FINISHED: the intake and servo stop and the flywheel drops back to idle speed.
 *
 * The whole thing (spin up + feeding) is never longer than TOTAL_MS (13 seconds). When that time is up
 * it stops and the autonomous moves on, no matter which step it was in.
 * Example: 2 seconds to spin up leaves 11 seconds of feeding.
 *
 * Turret.java skips its flywheel code in autonomous (the "if (!isAuton)" part), so this action
 * tells the flywheel motor what to do directly.
 */
@Config
public class AutonShoot extends Action {

    //the flywheel speed for every autonomous shot. It is a fixed number: it does not change with
    //the distance to the hive and it can not be changed on FTC Dashboard. To change it, change it here
    private static final double LAUNCH_VELOCITY = 1480;

    //longest the whole shot is allowed to take, counted from the moment the flywheel starts.
    //13000 = 13 seconds. When this runs out everything stops and the autonomous moves on
    public static double TOTAL_MS = 13000;

    //longest time to wait for the flywheel to get to speed. After this it
    //starts feeding anyway with whatever is left of TOTAL_MS (13 - 6 = 7 seconds of feeding)
    public static double SPIN_UP_TIMEOUT_MS = 6000;

    //how long the flywheel has to STAY at speed before the servo and intake turn on.
    //Without this, one lucky speed reading while the wheel is still speeding up would start the feeding.
    //300 = 0.3 seconds
    public static double AT_SPEED_HOLD_MS = 300;

    //what the shot is doing right now, in words. AutonBase puts this on the Driver Station as "SHOOT"
    private static String status = "not started";

    public static String getStatus() {
        return status;
    }


    private enum State {
        SPIN_UP,
        FEED,
        FINISHED
    }


    private State currentState = State.SPIN_UP;

    //time since the shot started (since start() was called)
    private final ElapsedTime shotTimer = new ElapsedTime();

    //how long the flywheel has been at speed without a break. It is set back to 0 on every loop
    //where the flywheel is NOT at speed
    private final ElapsedTime atSpeedTimer = new ElapsedTime();

    //the hive this shot is aimed at
    private final SubsystemConstants.TrackingGoal goal;


    public AutonShoot(SubsystemConstants.TrackingGoal goal) {
        this.goal = goal;
    }


    @Override
    public void start() {
        //start from the beginning every time, so the same action can be used more than once
        isComplete = false;
        currentState = State.SPIN_UP;
        shotTimer.reset();
        atSpeedTimer.reset();
        status = "1 SPIN UP, feed is OFF";

        Robot robot = Robot.getInstance();
        //tell Turret.java which hive this shot is for. This does not change the shot any more:
        //the turret stays still and the speed is always LAUNCH_VELOCITY. It only makes the
        //"Distance" and "Target Heading" lines on the Driver Station be about the right hive
        robot.turret.currentTargetGoal = goal;
    }


    @Override
    public void update() {
        Robot robot = Robot.getInstance();

        //the 13 second limit for the whole shot. It is checked first so it wins over everything else
        if (currentState != State.FINISHED && shotTimer.milliseconds() >= TOTAL_MS) {
            currentState = State.FINISHED;
        }

        switch (currentState) {

            case SPIN_UP:
                //flywheel on, nothing else
                runFlywheel(robot);
                robot.intake.activeIntake = false;
                robot.intake.reverseIntake = false;
                robot.transfer.transfer = false;

                //every loop the flywheel is NOT at speed, the "at speed" clock goes back to 0
                if (!flywheelAtSpeed(robot)) {
                    atSpeedTimer.reset();
                }

                //ready = the flywheel has been at speed, without a break, for AT_SPEED_HOLD_MS.
                //(the turret does not move in autonomous, so the flywheel is the only thing to wait for)
                boolean ready = atSpeedTimer.milliseconds() >= AT_SPEED_HOLD_MS;
                boolean waitedTooLong = shotTimer.milliseconds() >= SPIN_UP_TIMEOUT_MS;

                status = "1 SPIN UP, feed is OFF. speed " + Math.round(robot.launchMotor.getVelocity())
                        + " of " + Math.round(LAUNCH_VELOCITY);

                //move on when the flywheel is steady at speed, or when we have waited too long
                if (ready || waitedTooLong) {
                    currentState = State.FEED;
                    status = "2 FEEDING, started at " + Math.round(shotTimer.milliseconds()) + " ms because "
                            + (ready ? "the flywheel reached speed" : "it gave up waiting for the flywheel");
                }
                break;

            case FEED:
                //keep the flywheel at speed while the balls go through
                runFlywheel(robot);

                //intake pulls the balls in
                robot.intake.activeIntake = true;
                robot.intake.reverseIntake = false;

                //servo on, spinning forward (same direction as the right bumper in TeleOp)
                robot.transfer.transfer = true;
                robot.transfer.activeTransfer = true;
                robot.transfer.reverseTransfer = false;

                //no timer here: feeding keeps going until the 13 second limit at the top ends it
                break;

            case FINISHED:
                stopAll();
                isComplete = true;
                status = "3 DONE";
                break;
        }
    }


    //tells the flywheel to go to the launch speed, which is always LAUNCH_VELOCITY (1480)
    private void runFlywheel(Robot robot) {
        robot.launchMotor.setVelocity(LAUNCH_VELOCITY);
    }


    //true when the real flywheel speed is close enough to LAUNCH_VELOCITY (1480).
    //uses the same tolerance as TeleOp (Turret.launch_readyTolerance, which is 40),
    //so "at speed" means anywhere from 1440 to 1520
    private boolean flywheelAtSpeed(Robot robot) {
        double error = LAUNCH_VELOCITY - robot.launchMotor.getVelocity();
        return Math.abs(error) <= Turret.launch_readyTolerance;
    }


    private void stopAll() {
        Robot robot = Robot.getInstance();
        //intake and servo off
        robot.intake.activeIntake = false;
        robot.transfer.transfer = false;
        //flywheel back to idle speed, so the next shot spins up faster
        robot.launchMotor.setVelocity(Turret.launch_idlev);
    }


    @Override
    public void end() {
        stopAll();
    }
}
