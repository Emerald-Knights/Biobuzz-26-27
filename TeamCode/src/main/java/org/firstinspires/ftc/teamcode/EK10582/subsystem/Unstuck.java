//package org.firstinspires.ftc.teamcode.EK10582.subsystem;
//
//import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.GOPOSITION;
//import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.PUSHPOSITION;
//import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.STOPPOSITION;
//import org.firstinspires.ftc.robotcore.external.Telemetry;
//
//public class Unstuck extends Subsystem{
//
//    private double targetPosition = Double.NaN;
//    public boolean activeUnstuck;
//
//
//    public void init(boolean isAuton) {
//        targetPosition = Double.NaN;
//        Robot.getInstance().transferServo.setPosition(GOPOSITION);
//        activeUnstuck = false;
//    }
//
//    public void update(boolean isAuton) {
//
//        if (activeUnstuck) {
//            Robot.getInstance().transferServo.setPosition(PUSHPOSITION);
//        }
//        else {
//            Robot.getInstance().transferServo.setPosition(GOPOSITION);
//        }
//    }
//
//    public void stop() {
//        Robot.getInstance().transferServo.setPosition(GOPOSITION);
//    }
//
//    public void printToTelemetry(Telemetry telemetry) {
//        telemetry.addData("Transfer State: ", Robot.getInstance().transferServo.getPosition());
//    }
//
//}
//
//
//
//
//
//
