import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
public class Main {
    static Path currDirPath = Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize() ;
    static List<Job> jobs = new ArrayList<>() ;
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        String path = System.getenv("PATH");
        String[] pathDirs = path.split(":");

        while (true) {
            reapJobs() ;
            System.out.print("$ ");
            String input = sc.nextLine();

            List<String> words = parse(input) ;

            if(words.isEmpty()){
                continue ;
            }

            if(words.contains("|")){
                executePipeline(
                        splitPipeline(words)
                );
                continue;
            }

            String stdoutFile = null ;
            String stderrFile = null ;

            boolean stdoutAppend = false ;
            boolean stderrAppend = false ;

            boolean background = false ;

            List<String> commandWords = new ArrayList<>() ;

            for(int i = 0; i < words.size(); i++){
                String token = words.get(i);

                if(token.equals(">") || token.equals("1>")){
                    stdoutFile = words.get(i + 1);
                    stdoutAppend = false;
                    i++;
                }
                else if(token.equals(">>") || token.equals("1>>")){
                    stdoutFile = words.get(i + 1);
                    stdoutAppend = true;
                    i++;
                }
                else if(token.equals("2>")){
                    stderrFile = words.get(i + 1);
                    stderrAppend = false;
                    i++;
                }
                else if(token.equals("2>>")){
                    stderrFile = words.get(i + 1);
                    stderrAppend = true;
                    i++;
                }
                else{
                    commandWords.add(words.get(i));
                }
            }

            String command = commandWords.get(0) ;
            String result = "" ;

            if(!commandWords.isEmpty() && commandWords.get(commandWords.size() -1).equals("&")){
                background = true ; 
                commandWords.remove(commandWords.size() -1) ;
            }

            if(commandWords.size() > 1){
                result = String.join(" " , commandWords.subList(1, commandWords.size())) ;
            }

            if(command.equals("pwd")){        
                String output = currDirPath.toString() + "\n";

                if(stdoutFile != null){
                    writeToFile(stdoutFile, output, stdoutAppend);
                }else{
                    System.out.print(output);
                }

                if(stderrFile != null){
                    writeToFile(stderrFile, "", stderrAppend);
                }
            }else if (command.equals("exit")) {
                break;
            } else if (command.equals("echo")) {
                String output = result + "\n" ;
                
                if(stdoutFile != null){
                    writeToFile(stdoutFile, output, stdoutAppend);
                }else{
                    System.out.print(output);
                }

                if(stderrFile != null){
                    writeToFile(stderrFile, "", stderrAppend);
                }
            }else if (command.equals("cd")) {
                String target ;
                if(result.length() > 1){
                    target = result ;
                }else{
                    target = System.getenv("HOME") ;
                }

                if(target == null){
                    target = System.getProperty("user.home") ;
                }

                if(target.equals("~")){
                    target = System.getProperty("user.home") ;
                }

                Path newDirPath = currDirPath.resolve(target).normalize() ;

                if(Files.isDirectory(newDirPath)){
                    currDirPath = newDirPath ;
                }else{
                    String error = "cd: " + target +  ": No such file or directory\n";

                    if(stderrFile != null){
                        writeToFile(
                            stderrFile,
                            error,
                            stderrAppend
                        );
                    }else{
                        System.err.print(error);
                    }
                }
            } else if (command.equals("type")) {
                String output = type(result) + "\n";

                if(stdoutFile != null){
                    writeToFile(stdoutFile, output, stdoutAppend);
                }else{
                    System.out.print(output);
                }

                if(stderrFile != null){
                    writeToFile(stderrFile, "", stderrAppend);
                }
            }else if (command.equals("jobs")) {
                List<Job> completed = new ArrayList<>();

                int n = jobs.size();

                for(int i = 0; i < n; i++) {
                
                    Job job = jobs.get(i);
                
                    String marker = " ";
                
                    if(i == n - 1) {
                        marker = "+";
                    }
                    else if(i == n - 2) {
                        marker = "-";
                    }
                
                    String status;
                
                    if(job.process.isAlive()) {
                        status = "Running";
                    } else {
                        status = "Done";
                        completed.add(job);
                    }
                
                    System.out.println(
                        "[" + job.jobId + "]" +
                        marker +
                        "  " +
                        String.format("%-21s", status) +
                        job.command
                    );
                }
            
                jobs.removeAll(completed);
            } else {
                if(getExecutable(command) != null){
                    ProcessBuilder pb = new ProcessBuilder(commandWords) ;
                    pb.directory(currDirPath.toFile()) ;
                    
                    if(stdoutFile != null){
                        if(stdoutAppend){
                            pb.redirectOutput(
                                ProcessBuilder.Redirect.appendTo(
                                    new File(stdoutFile)
                                )
                            );
                        }else{
                            pb.redirectOutput(
                                ProcessBuilder.Redirect.to(
                                    new File(stdoutFile)
                                )
                            );
                        }
                    }

                    if(stderrFile != null){
                        if(stderrAppend){
                            pb.redirectError(
                                ProcessBuilder.Redirect.appendTo(
                                    new File(stderrFile)
                                )
                            );
                        }else{
                            pb.redirectError(
                                ProcessBuilder.Redirect.to(
                                    new File(stderrFile)
                                )
                            );
                        }
                    }

                    if(background){
                        if(stdoutFile == null){
                            pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                        }
                    
                        if(stderrFile == null){
                            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                        }
                    }
                    
                    Process process = pb.start();
                    if(background){
                        int jobId = getNextJobId() ;
                        System.out.println("[" + jobId + "] " + process.pid());
                        jobs.add(
                            new Job(
                                jobId,
                                process.pid(),
                                String.join(" ", commandWords),
                                "Running",
                                process
                            )
                        );
                    
                    }
                    else{
                        if(stdoutFile == null){
                            process.getInputStream().transferTo(System.out);
                        }
                    
                        if(stderrFile == null){
                            process.getErrorStream().transferTo(System.err);
                        }
                    
                        process.waitFor();
                    }
                }else{
                    String error = command + ": command not found\n";

                    if(stderrFile != null){
                        writeToFile(
                            stderrFile,
                            error,
                            stderrAppend
                        );
                    }else{
                        System.err.print(error);
                    }
                }
            }
        }

        sc.close();
    }

    static List<String> parse(String input){
        List<String> args = new ArrayList<>() ;
        StringBuilder current = new StringBuilder() ;

        boolean inSingleQuotes = false ;
        boolean inDoubleQuotes = false ;
        boolean escaped = false ;

        for(int i=0 ; i<input.length() ; i++){
            char ch = input.charAt(i) ;

            if (escaped) {
                current.append(ch);
                escaped = false;
                continue;
            }

            if(!inSingleQuotes && !inDoubleQuotes && ch == '\\'){
                escaped = true ;
            }else if(inDoubleQuotes && ch == '\\'){
                if(i+1 < input.length()){
                    char next = input.charAt(i+1) ;

                    if(next == '"' || next == '\\'){
                        current.append(next) ;
                        i++ ;
                    }else{
                        current.append('\\') ;
                    }
                }else{
                    current.append('\\') ;
                }
            }else if(ch == '\'' && !inDoubleQuotes){
                inSingleQuotes = !inSingleQuotes ;
            }else if(ch == '"' && !inSingleQuotes){
                inDoubleQuotes = !inDoubleQuotes ;
            }else if(!inSingleQuotes && !inDoubleQuotes && ch == '|'){
                if(current.length() > 0){
                    args.add(current.toString()) ;
                    current.setLength(0);
                }

                args.add("|") ;
            }else if(Character.isWhitespace(ch) && !inSingleQuotes && !inDoubleQuotes){
                if(current.length() > 0){
                    args.add(current.toString()) ;
                    current.setLength(0);
                }
            }else{
                current.append(ch) ;
            }
        }

        if(current.length() > 0){
            args.add(current.toString()) ;
        }

        return args ;
    }

    static boolean isBuiltin(String cmd){
        return cmd.equals("echo") ||
               cmd.equals("type") ||
               cmd.equals("pwd")  ||
               cmd.equals("cd")   ||
               cmd.equals("jobs") ||
               cmd.equals("exit");
    }

    static String runBuiltin(
        List<String> commandWords
    ){
        String command = commandWords.get(0);

        if(command.equals("echo")){
            if(commandWords.size() == 1){
                return "\n";
            }

            return String.join(
                " ",
                commandWords.subList(1, commandWords.size())
            ) + "\n";
        }

        if(command.equals("pwd")){
            return currDirPath.toString() + "\n";
        }

        if(command.equals("type")){
            String arg =
                commandWords.size() > 1
                ? commandWords.get(1)
                : "";

            return type(arg) + "\n";
        }

        if(command.equals("jobs")){

            StringBuilder sb =
                new StringBuilder();

            int n = jobs.size();

            for(int i = 0; i < n; i++){

                Job job = jobs.get(i);

                String marker = " ";

                if(i == n - 1){
                    marker = "+";
                }
                else if(i == n - 2){
                    marker = "-";
                }

                String status =
                    job.process.isAlive()
                    ? "Running"
                    : "Done";

                sb.append(
                    "[" + job.jobId + "]" +
                    marker +
                    "  " +
                    String.format("%-21s", status) +
                    job.command +
                    "\n"
                );
            }
            return sb.toString();
        }   

        return "";
    }

    static String type(String command) {
        String[] commands = {"exit", "echo", "type" , "pwd" , "cd" , "jobs"};
        String path = System.getenv("PATH");
        String[] pathDirs = path.split(":");

        for (int i = 0; i < commands.length; i++) {
            if (commands[i].equals(command)) {
                return command + " is a shell builtin";
            }
        }

        for (int i = 0; i < pathDirs.length; i++) {
            File file = new File(pathDirs[i], command);
            if (file.exists() && file.canExecute()) {
                return command + " is " + file.getAbsolutePath();
            }
        }

        return command + ": not found";
    }

    static String getExecutable(String command){
        String path = System.getenv("PATH") ;
        String[] pathDirs = path.split(":") ;

        for(int i=0 ; i<pathDirs.length ; i++){
            File file = new File(pathDirs[i] , command) ;

            if(file.exists() && file.canExecute()){
                return file.getAbsolutePath() ;
            }
        }

        return null ;
    }

    static void writeToFile(String file , String content , boolean append) throws Exception {
        if(append){
            Files.writeString(
                Paths.get(file),
                content,
                java.nio.file.StandardOpenOption.CREATE,
                java.nio.file.StandardOpenOption.APPEND
            );
        }else{
            Files.writeString(
                Paths.get(file),
                content,
                java.nio.file.StandardOpenOption.CREATE,
                java.nio.file.StandardOpenOption.TRUNCATE_EXISTING
            );
        }
    }

    static void reapJobs() {

        List<Job> completed = new ArrayList<>();

        int n = jobs.size();

        for(int i = 0; i < n; i++) {

            Job job = jobs.get(i);

            if(!job.process.isAlive()) {

                String marker = " ";

                if(i == n - 1) {
                    marker = "+";
                }
                else if(i == n - 2) {
                    marker = "-";
                }

                System.out.println(
                    "[" + job.jobId + "]" +
                    marker +
                    "  " +
                    String.format("%-21s", "Done") +
                    job.command
                );

                completed.add(job);
            }
        }

        jobs.removeAll(completed);
    }

    static int getNextJobId() {
        int max = 0;
        
        for(Job job : jobs){
            max = Math.max(max, job.jobId);
        }
    
        return max + 1;
    }

    static List<List<String>> splitPipeline(
        List<String> words
    ){
        List<List<String>> commands =
                new ArrayList<>();

        List<String> current =
                new ArrayList<>();

        for(String token : words){

            if(token.equals("|")){
                commands.add(current);
                current = new ArrayList<>();
            }
            else{
                current.add(token);
            }
        }

        commands.add(current);

        return commands;
    }

    static void executePipeline(
        List<List<String>> commands
    ) throws Exception {

        // Case 1: last command is builtin
        // Example:
        // ls | type exit
        List<String> lastCmd =
                commands.get(commands.size() - 1);

        if(isBuiltin(lastCmd.get(0))){
            System.out.print(
                    runBuiltin(lastCmd)
            );
            return;
        }

        // Case 2: first command is builtin
        // Example:
        // echo hello | wc
        if(commands.size() == 2 &&
           isBuiltin(commands.get(0).get(0)) &&
           !isBuiltin(commands.get(1).get(0))){

            String data =
                    runBuiltin(commands.get(0));

            ProcessBuilder pb =
                    new ProcessBuilder(
                            commands.get(1)
                    );

            pb.directory(
                    currDirPath.toFile()
            );

            Process process = pb.start();

            process.getOutputStream()
                   .write(data.getBytes());

            process.getOutputStream()
                   .close();

            Thread outThread =
                    new Thread(() -> {
                        try{
                            process.getInputStream()
                                   .transferTo(System.out);
                        }catch(Exception ignored){}
                    });

            Thread errThread =
                    new Thread(() -> {
                        try{
                            process.getErrorStream()
                                   .transferTo(System.err);
                        }catch(Exception ignored){}
                    });

            outThread.start();
            errThread.start();

            process.waitFor();

            outThread.join();
            errThread.join();

            return;
        }

        // Case 3: all external commands
        // Example:
        // cat file | head -n 3 | wc
        List<ProcessBuilder> builders =
                new ArrayList<>();

        for(List<String> cmd : commands){

            ProcessBuilder pb =
                    new ProcessBuilder(cmd);

            pb.directory(
                    currDirPath.toFile()
            );

            pb.redirectError(
                    ProcessBuilder.Redirect.INHERIT
            );

            builders.add(pb);
        }

        List<Process> processes =
                ProcessBuilder.startPipeline(
                        builders
                );

        Process last =
                processes.get(
                        processes.size() - 1
                );

        last.getInputStream()
            .transferTo(System.out);

        for(Process p : processes){
            p.waitFor();
        }
    }
}

class Job{
    int jobId;
    long pid;
    String command;
    String status;
    Process process ;

    Job(int jobId, long pid, String command, String status , Process process){
        this.jobId = jobId;
        this.pid = pid;
        this.command = command;
        this.status = status;
        this.process = process ;
    }
}
