package org.firstinspires.ftc.teamcode.EK10582.subsystem;


import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.TrackingGoal.BLUEBACK;
import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.TrackingGoal.BLUEFRONT;
import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.TrackingGoal.REDBACK;
import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.TrackingGoal.REDFRONT;
import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.TurretStates.AUTO;
import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.TurretStates.MANUAL;
import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.TurretStates.SEMIMANUAL;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;
import com.acmerobotics.dashboard.config.Config;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.YawPitchRollAngles;
import org.firstinspires.ftc.teamcode.EK10582.StaticStore;
import org.firstinspires.ftc.teamcode.pedro.Constants;

@Config
public class Turret extends Subsystem {

    public Follower follower;
    private final ElapsedTime imuTimer = new ElapsedTime();
    public static double launchSlewRate =5000; // ticks/sec^2

    private double currentLaunchVelocity = 0;
    private final ElapsedTime launchTimer = new ElapsedTime();

    //tuned with the Flywheel PIDF Tuner at target 1150. F was set by hand so the error sits near 0
    public static double P = 55.25, I = 0, D = 0, F = 17.7;
    public static double kP = .014, kD = 0.00000, kFF = 0.0022;
    public double turretRotationInput;
    public boolean aimAssist;
    public boolean activeLaunch;
    public boolean reverseLaunch;
    public boolean manualOverride;
    //While this is true the turret is locked in place: its motor gets no power, so it does not
    //turn, whatever mode it is in and whatever the stick is doing.
    //TeleOp: true while gamepad 2's right bumper is held.
    //Autonomous: true the whole time (set in init), so the turret never moves in autonomous
    public boolean holdStill = false;
    public double turretSpinPower;
    boolean latePress = false;

    //battery voltage while the wheel was running when F was tuned
    public static double NOMINAL_VOLTAGE = 12.94;
    public static double voltageAlpha = 0.2;
    private VoltageSensor batterySensor;
    private double voltageFilt = NOMINAL_VOLTAGE;
    private double lastAppliedF = 0;
    private final ElapsedTime voltageTimer = new ElapsedTime();

    public double wantedTurretAngle;

    private double errorFilt = 0.0;
    private boolean errorFiltInit = false;
    private double lastErrorFilt = 0.0;
    private double derivFilt = 0.0;

    // Tune these
    public static double alpha = 1;        // error filter (0.1–0.3)
    public static double derivAlpha = 0.1;   // derivative filter (0.1–0.3)
    public static double kS = 0.06;           // static friction feedforward (0.0–0.08)

    public boolean locked = false;
    public static double lockInDeg = 1.3;   // enter lock
    public static double lockOutDeg = 1.8;  // exit lock (must be > lockInDeg)
    public static double unlockTurnSpeed = 15;
    public double lastPowerCmd = 0.0;
    private double lastYawDeg = 0.0;
    private double lastImuTime = 0.0;
    private double yawRateDegPerSec = 0.0;


    // ... other variables like kP, kD, etc.
    private double lastError = 0;

    public double targetLaunchVelocity;

    public static double launch_basev = 1010;

    public static double launch_increment = 2.3;

    public static double launch_maxv = 1200;

    public static double launch_idlev = 850;

    //how close the flywheel has to be to its target speed to count as "at speed", in ticks per second
    public static double launch_readyTolerance = 40;

    //true while launching and the flywheel is within launch_readyTolerance of its target speed
    public boolean flywheelAtSpeed = false;

    public Pose pose;

    public String invalid;

    public boolean detection;

    public double distance;

    public SubsystemConstants.TrackingGoal currentTargetGoal = SubsystemConstants.TrackingGoal.REDFRONT;

    public SubsystemConstants.TurretStates currentState = MANUAL;

    public double xPose;
    public double yPose;
    public double botHeading;
    public double targetHeading;
    public double error;
    public double currentHeading;
    public double targetX;
    public double targetY;

    public static double TICKS_PER_TURRET_REV = 103.8 * 65.0 / 45.0;

    public static double max_deg = 170;
    public static double min_deg = -170;

    private double getTurretAngleDeg(){
        return Robot.getInstance().spinMotor.getCurrentPosition()/ TICKS_PER_TURRET_REV * 360.0;
    }
    public double getError() {
        error = targetHeading - currentHeading;
        return error;
    }

    public void flyWheelStop() {
        Robot.getInstance().launchMotor.setPower(0);
    }

    public void onNoTarget() {
        errorFiltInit = false;  // resets filter so we don't spike on reacquire
        derivFilt = 0;
        locked = false;
    }

    private double getYawDeg() {
        YawPitchRollAngles a = Robot.getInstance().imu.getRobotYawPitchRollAngles();
        return a.getYaw(AngleUnit.DEGREES);
    }

    public static double MAX_POWER = 0.16; // test it later
    public static double maxDelta = 0.11;
    private double power = 0;
    private final ElapsedTime timer = new ElapsedTime();

    public void setkP(double newKP) {
        kP = newKP;
    }

    public void setkD(double newKD) {
        kD = newKD;
    }

    public double getkD() {
        return kD;
    }

    public void resetTimer() {
        timer.reset();
    }

    public void updateTarget(){
        if (currentTargetGoal == REDFRONT) {
            targetX = 57.75;
            targetY = 56;
        }

        if (currentTargetGoal == REDBACK) {
            targetX = 57.75;
            targetY = 84.5;
        }

        if (currentTargetGoal == BLUEFRONT) {
            targetX = 83.66;
            targetY = 84.5;
        }

        if (currentTargetGoal == BLUEBACK) {
            targetX = 83.66;
            targetY = 56;
        }
        distance = Math.hypot(targetX - xPose, targetY - yPose);
    }
    // slew rate limiter for flywheel
    public double limitLaunchVelocity(double targetVelocity) {

        double dt = launchTimer.seconds();
        launchTimer.reset();

        double maxChange = launchSlewRate * dt * 2;

        double velocityChange = targetVelocity - currentLaunchVelocity;

        velocityChange = Range.clip(
                velocityChange,
                -maxChange,
                maxChange
        );

        currentLaunchVelocity += velocityChange;

        return currentLaunchVelocity;
    }

    public void turretUpdate(double currentHeading, double robotYawRateDegPerSec) {
        double deltaTime = timer.seconds();
        timer.reset();
        deltaTime = Math.max(deltaTime, 1e-3);


        targetHeading = Math.atan2(targetY - yPose, targetX - xPose);
        targetHeading = Math.toDegrees(targetHeading);
        wantedTurretAngle = AngleUnit.normalizeDegrees(targetHeading - botHeading);
        double turretAngle = getTurretAngleDeg();
        double targetTurretAngle = Range.clip(wantedTurretAngle, min_deg, max_deg);
        double error = targetTurretAngle - turretAngle;

        // --- Low-pass filter the error ---
        if (!errorFiltInit) {
            errorFilt = error;
            lastErrorFilt = errorFilt;
            derivFilt = 0.0;
            errorFiltInit = true;
        } else {
            errorFilt = (1 - alpha) * errorFilt + alpha * error;
        }


        // --- Deadband in degrees ---
        double absErr = Math.abs(errorFilt);


        if (locked) {
            if (absErr > lockOutDeg) locked = false;
        } else {
            if (absErr < lockInDeg) locked = true;
        }

        if (Math.abs(robotYawRateDegPerSec) > unlockTurnSpeed) {
            locked = false;
        }

        if (locked) {
            power = 0;
            Robot.getInstance().spinMotor.setPower(0);
            lastPowerCmd = 0;


            derivFilt = 0;           // kill D chatter
            lastError = error;
            lastErrorFilt = errorFilt;


            return;
        }
        //      Derivative using dt, and filter derivative ---
        double dErr = 0.0;
        if (deltaTime > 0) {
            dErr = (errorFilt - lastErrorFilt) / deltaTime;
        }
        derivFilt = (1 - derivAlpha) * derivFilt + derivAlpha * dErr;


        // --- PD output ---
        double output = (kP * errorFilt) + (kD * derivFilt);


        output += kFF * (-robotYawRateDegPerSec); // Feedforward: counteract robot rotation so tx doesn't "run away"


        // Optional static friction compensation (start with kS = 0)
        if (Math.abs(output) > 1e-6) {
            output += Math.signum(output) * kS;
        }


        if (Math.abs(output) < 0.005) output = 0;


        // Clamp
        power = Range.clip(output, -MAX_POWER, MAX_POWER);
        power = Range.clip(power, lastPowerCmd - maxDelta, lastPowerCmd + maxDelta);
        if (turretAngle >= max_deg && power > 0)
            power = 0;
        if (turretAngle <= min_deg && power < 0)
            power = 0;
        lastPowerCmd = power;
        Robot.getInstance().spinMotor.setPower(power);


        // Update stored errors
        lastError = error;          // raw error for telemetry if you want
        lastErrorFilt = errorFilt;

    }
    public void cycleState() {
        switch (currentState) {
            case SEMIMANUAL:
                currentState = AUTO;
                break;
            case AUTO:
                currentState = MANUAL;
                break;
            case MANUAL:
                currentState = SEMIMANUAL;
                break;
        }
    }
    public void init(boolean isAuton) {
        launchTimer.reset();
        currentLaunchVelocity = 0;
        manualOverride = false;
        //the turret starts in MANUAL in both autonomous and TeleOp
        //(TeleOp used to start in SEMIMANUAL)
        currentState = MANUAL;
        if (isAuton){
            Robot.getInstance().spinMotor.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            Robot.getInstance().spinMotor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        }
        activeLaunch = false;
        //autonomous: locked in place for the whole run. TeleOp: free until the right bumper is held
        holdStill = isAuton;

        follower = Constants.create(Robot.getInstance().hardwareMap);

        pose = follower.pose();
        xPose = pose.x();
        yPose = pose.y();
        botHeading = Math.toDegrees(pose.heading());


        if (StaticStore.currentPose != null) {
            follower.setPose(StaticStore.currentPose);
        } else {
            follower.setPose(new Pose(56, 8, Math.toRadians(90))); // Fallback for testing TeleOp directly
        }        PIDFCoefficients pidfCoefficients =  new PIDFCoefficients(P,I,D,F);
        PIDFCoefficients turretpidf = new PIDFCoefficients(kP,0,kD,kFF);
        // Flywheel direction: overrides the REVERSE set in Robot.init(). Flip back to REVERSE to undo.
        Robot.getInstance().launchMotor.setDirection(DcMotorSimple.Direction.FORWARD);
        Robot.getInstance().launchMotor.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, pidfCoefficients);
        Robot.getInstance().launchMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        Robot.getInstance().spinMotor.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, turretpidf);
        Robot.getInstance().spinMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        currentHeading = Math.toDegrees(pose.heading());
        lastImuTime = imuTimer.seconds();
        lastYawDeg = Math.toDegrees(follower.pose().heading());
        imuTimer.reset();

        batterySensor = Robot.getInstance().hardwareMap.voltageSensor.iterator().next();
        voltageFilt = batterySensor.getVoltage();

    }


    public void update(boolean isAuton) {


        follower.update();
        pose = follower.pose();
        StaticStore.currentPose = pose;
        xPose = pose.x();
        yPose = pose.y();
        botHeading = Math.toDegrees(pose.heading());
        currentHeading = AngleUnit.normalizeDegrees(botHeading + getTurretAngleDeg());
        updateTarget();

        double now = imuTimer.seconds();
        double dt = Math.max(now - lastImuTime, 1e-3);
        lastImuTime = now;
        double yawDeg = botHeading;
        double yawChange = AngleUnit.normalizeDegrees(yawDeg - lastYawDeg);
        yawRateDegPerSec = yawChange / dt;
        lastYawDeg = yawDeg;


        if (holdStill) {
            //right bumper held (or autonomous): the turret is locked in place. No power to the turret motor, and
            //the motor is set to BRAKE (in init), so it resists being pushed.
            //This is checked first, so it beats the stick and the automatic aiming in every mode
            Robot.getInstance().spinMotor.setPower(0);
            lastPowerCmd = 0;
            //clears the old aiming numbers, so if the turret is in SEMIMANUAL or AUTO it starts
            //aiming fresh when the bumper is let go
            onNoTarget();
        }
        else if(currentState == MANUAL){
            if(Math.abs(turretRotationInput) > 0.1){
                turretSpinPower = turretRotationInput*0.4; //can change the increment value
                //stick left = turret left. This used to be -turretSpinPower, which turned it the wrong way
                Robot.getInstance().spinMotor.setPower(turretSpinPower);
            }else{
                Robot.getInstance().spinMotor.setPower(0);
            }
        }
        else if (currentState == SEMIMANUAL){
            if(Math.abs(turretRotationInput) > 0.1){
                turretSpinPower = turretRotationInput*0.25; //can change the increment value
                //same direction as MANUAL: stick left = turret left (used to be -turretSpinPower)
                Robot.getInstance().spinMotor.setPower(turretSpinPower);
            }
            else {
                turretUpdate(currentHeading, yawRateDegPerSec);
            }

        }
        else if(currentState == SubsystemConstants.TurretStates.AUTO){
            turretUpdate(currentHeading, yawRateDegPerSec);

        }

        targetLaunchVelocity = launch_basev + launch_increment * distance;
        targetLaunchVelocity = Range.clip(targetLaunchVelocity, 0, launch_maxv);

        if (voltageTimer.seconds() > 0.25) {
            voltageTimer.reset();
            voltageFilt += voltageAlpha * (batterySensor.getVoltage() - voltageFilt);

            double compF = F * (NOMINAL_VOLTAGE / voltageFilt);
            if (Math.abs(compF - lastAppliedF) > 0.01 * F) {
                Robot.getInstance().launchMotor.setPIDFCoefficients(
                        DcMotor.RunMode.RUN_USING_ENCODER,
                        new PIDFCoefficients(P, I, D, compF));
                lastAppliedF = compF;
            }
        }

        //only true while launching, so it goes back to false as soon as launching stops
        flywheelAtSpeed = false;

        if (!isAuton) {
            if (activeLaunch) {
                double limitedVelocity =
                        limitLaunchVelocity(targetLaunchVelocity);

                Robot.getInstance().launchMotor.setVelocity(limitedVelocity);

                //how far the real flywheel speed is from the speed we want
                double speedError = targetLaunchVelocity - Robot.getInstance().launchMotor.getVelocity();
                flywheelAtSpeed = Math.abs(speedError) <= launch_readyTolerance;
            }
            else if (reverseLaunch) {
                Robot.getInstance().launchMotor.setPower(-0.2);
                currentLaunchVelocity = 0;
                launchTimer.reset();
            }else {
                double limitedVelocity = limitLaunchVelocity(launch_idlev);
                Robot.getInstance().launchMotor.setVelocity(limitedVelocity);

            }
        }

        if(manualOverride) {
            Robot.getInstance().spinMotor.setPower(turretSpinPower);

        }

    }

    public void stop() {
        Robot.getInstance().spinMotor.setPower(0);
        Robot.getInstance().launchMotor.setPower(0);

    }

    public void printToTelemetry(Telemetry telemetry) {
        telemetry.addData("X", xPose);
        telemetry.addData("Y", yPose);
        telemetry.addData("Shooter Field Heading", currentHeading);
        telemetry.addData("Target Heading", targetHeading);
        telemetry.addData("Bot Heading", botHeading);
        telemetry.addData("Wanted Turret Angle", wantedTurretAngle);
        telemetry.addData("Power", Robot.getInstance().launchMotor.getVelocity());
        telemetry.addData("Turret Angle", getTurretAngleDeg());
        telemetry.addData("Distance", distance);
        telemetry.addData("Turret State: ", currentState);
        telemetry.addData("Target Launch Velocity", targetLaunchVelocity);
        telemetry.addData("Turret Ticks", Robot.getInstance().spinMotor.getCurrentPosition());
        telemetry.addData("Robot Turn Speed", yawRateDegPerSec);
        telemetry.addData("Turret Error", lastError);

        double angle = getTurretAngleDeg();
        boolean atSoftBlock = angle >= max_deg || angle <= min_deg;
        boolean goalOutOfReach = wantedTurretAngle > max_deg || wantedTurretAngle < min_deg;
        telemetry.addData("Turret At Soft Block", atSoftBlock);
        telemetry.addData("Goal Out Of Reach", goalOutOfReach);

        telemetry.addData("kP", kP);
        telemetry.addData("kD", kD);
        telemetry.addData("kFF", kFF);
        telemetry.addData("Flywheel Target",
                targetLaunchVelocity);

        telemetry.addData("Flywheel Actual",
                Robot.getInstance().launchMotor.getVelocity());

        telemetry.addData("Flywheel Error",
                targetLaunchVelocity -
                        Robot.getInstance().launchMotor.getVelocity());
    }
}



