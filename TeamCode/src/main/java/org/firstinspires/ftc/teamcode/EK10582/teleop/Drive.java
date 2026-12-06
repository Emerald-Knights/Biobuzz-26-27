package org.firstinspires.ftc.teamcode.EK10582.teleop;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import org.firstinspires.ftc.teamcode.EK10582.EKLinear;
import org.firstinspires.ftc.teamcode.EK10582.subsystem.Flower;
import org.firstinspires.ftc.teamcode.EK10582.subsystem.Subsystem;
import org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants;

@TeleOp(name="New Drive")
public class Drive extends EKLinear {

    @Override
    public void runOpMode() {
        waitForStart();

        while (opModeIsActive()) {
            //drive
            robot.mecanumDrive.lx = driverStation.getLeftStickX();
            robot.mecanumDrive.ly = driverStation.getLeftStickY();
            robot.mecanumDrive.rx = driverStation.getRightStickX();

            //slowmode
            if (driverStation.getLB1()) {
                if (robot.mecanumDrive.slowMode == 0.5)
                    robot.mecanumDrive.slowMode = 0.8;
                else
                    robot.mecanumDrive.slowMode = 0.5;
            }

            //driver 2 controls
            if (driverStation.gamepad2.b) {
                robot.transfer.activeTransfer = false;
                robot.transfer.reverseTransfer = true;
                robot.transfer.transfer = true;
                robot.intake.reverseIntake = true;
            }
            else if (!driverStation.gamepad2.b && !gamepad2.y){
                robot.transfer.transfer = false;
                robot.intake.reverseIntake = false;
            }
            // flywheel: right bumper launches. Y and B do not touch it.
            // Commented out: B used to spin the flywheel backwards. Uncomment the next line to bring it back.
//            robot.turret.reverseLaunch = driverStation.gamepad2.b;
            robot.turret.reverseLaunch = false;
            robot.turret.activeLaunch = driverStation.gamepad2.right_bumper;
            // while the right bumper is held, the turret is locked in place and does not turn (see Turret.holdStill)
            robot.turret.holdStill = driverStation.gamepad2.right_bumper;

            // turret target goal
            if (driverStation.gamepad2.dpad_up) {
                robot.turret.currentTargetGoal = SubsystemConstants.TrackingGoal.REDFRONT;
                robot.turret.onNoTarget();
            } else if (driverStation.gamepad2.dpad_down) {
                robot.turret.currentTargetGoal = SubsystemConstants.TrackingGoal.REDBACK;
                robot.turret.onNoTarget();
            } else if (driverStation.gamepad2.dpad_left) {
                robot.turret.currentTargetGoal = SubsystemConstants.TrackingGoal.BLUEBACK;
                robot.turret.onNoTarget();
            } else if (driverStation.gamepad2.dpad_right) {
                robot.turret.currentTargetGoal = SubsystemConstants.TrackingGoal.BLUEFRONT;
                robot.turret.onNoTarget();
            }

            if (driverStation.getA2()) {
                robot.flower.cycleState();
            }

            // Intake while gamepad2 Y is held down
            if (gamepad2.y) {
                robot.transfer.transfer = true;
                // servo runs in reverse, against the intake
                robot.transfer.activeTransfer = false;
                robot.transfer.reverseTransfer = true;
                robot.intake.activeIntake = true;
            }
            else if (!driverStation.gamepad2.b && !gamepad2.y){
                robot.transfer.transfer = false;
                robot.intake.activeIntake = false;
            }

            // Right bumper (launching): the servo is off until the flywheel is at launch speed
            // (within Turret.launch_readyTolerance of the target), then it feeds forward at Transfer.feedSpeed.
            // It does the same thing whether or not Y is held.
            // This must stay after the Y block so it wins over it.
            if (driverStation.gamepad2.right_bumper) {
                robot.transfer.transfer = robot.turret.flywheelAtSpeed;
                robot.transfer.activeTransfer = true;
                robot.transfer.reverseTransfer = false;
            }


            robot.turret.turretRotationInput = driverStation.gamepad2.left_stick_x; // controls the spin
            if (driverStation.getLB2()) {
                robot.turret.cycleState();
            }

            // First line on the screen. True only while the right bumper is held AND the flywheel is at
            // launch speed, which is exactly when the servo is feeding. False the rest of the time.
            boolean readyToShoot = driverStation.gamepad2.right_bumper && robot.turret.flywheelAtSpeed;
            allTelemetry.addData("READY TO SHOOT", readyToShoot);

            telemetry.addData("Reset: ", driverStation.getReset());
            telemetry.addData("rawRB", gamepad2.right_bumper);

            // robot.update() MUST run every loop iteration outside of any conditional!
            robot.update();
        }
    }
}
