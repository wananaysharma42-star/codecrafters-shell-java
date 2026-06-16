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
            }else if(command.substring(0 , 5).equals("echo")){
                System.out.println(command.substring(5, command.length()));
            }else if(command.substring(0 , 5).equals("type")){
                if(command.substring(5, command.length()).equals("exit")){
                    System.out.println(command.substring(5, command.length()) + " is a shell builtin");
                }else if(command.substring(5, command.length()).equals("echo")){
                    System.out.println(command.substring(5, command.length()) + " is a shell builtin");
                }else if(command.substring(5, command.length()).equals("type")){
                    System.out.println(command.substring(5, command.length()) + " is a shell builtin");
                }else{
                    System.out.println(command.substring(5, command.length()) + ": not found");
                }
            }else{
                System.out.println(command + ": command not found");
            }
        }
    }
}
