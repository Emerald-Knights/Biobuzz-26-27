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
                robot.turret.reverseLaunch = true;
            }
            else if (!driverStation.gamepad2.b && !gamepad1.right_bumper){
                robot.transfer.transfer = false;
                robot.intake.reverseIntake = false;
                robot.turret.reverseLaunch = false;
            }
            robot.turret.activeLaunch = driverStation.gamepad2.right_bumper;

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

            // Transfer logic while RB1 is held down
            if (gamepad1.right_bumper) {
                robot.transfer.transfer = true;
                robot.transfer.activeTransfer = true;
                robot.turret.reverseLaunch = true;
                robot.intake.activeIntake = true;
            }
            else if (!driverStation.gamepad2.b && !gamepad1.right_bumper){
                robot.transfer.transfer = false;
                robot.turret.reverseLaunch = false;
                robot.intake.activeIntake = false;
            }


            robot.turret.turretRotationInput = driverStation.gamepad2.left_stick_x; // controls the spin
            if (driverStation.getLB2()) {
                robot.turret.cycleState();
            }

            telemetry.addData("Reset: ", driverStation.getReset());
            telemetry.addData("rawRB", gamepad2.right_bumper);

            // robot.update() MUST run every loop iteration outside of any conditional!
            robot.update();
        }
    }
}
