import java.util.Scanner;
public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
        while(true){
            System.out.print("$ ");
            Scanner sc = new Scanner(System.in) ;

            String command = sc.nextLine() ;

            if(command.equals("exit")){
                break ;
            }else if(command.equals("echo")){
                System.out.println(command);
            }else{
                System.out.println(command + ": command not found");
            }
        }
    }
}
