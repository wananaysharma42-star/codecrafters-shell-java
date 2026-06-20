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
            List<String> left ;
            List<String> right ;

            if(words.isEmpty()){
                continue ;
            }

            int pipeIndex = words.indexOf("|") ;

            if(pipeIndex != -1){
                left = new ArrayList<>(words.subList(0, pipeIndex));
                right = new ArrayList<>(words.subList(pipeIndex + 1, words.size()));

                executePipeline(left, right);
                continue ;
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

    static void executePipeline(
        List<String> left,
        List<String> right
    ) throws Exception {
    
        ProcessBuilder pb1 = new ProcessBuilder(left);
        ProcessBuilder pb2 = new ProcessBuilder(right);
    
        pb1.directory(currDirPath.toFile());
        pb2.directory(currDirPath.toFile());
    
        Process p1 = pb1.start();
        Process p2 = pb2.start();
    
        Thread pipeThread = new Thread(() -> {
            try {
                p1.getInputStream().transferTo(
                    p2.getOutputStream()
                );
            } catch (Exception ignored) {
            } finally {
                try {
                    p2.getOutputStream().close();
                } catch (Exception ignored) {
                }
            }
        });
    
        Thread p1ErrThread = new Thread(() -> {
            try {
                p1.getErrorStream().transferTo(System.err);
            } catch (Exception ignored) {
            }
        });
    
        Thread p2OutThread = new Thread(() -> {
            try {
                p2.getInputStream().transferTo(System.out);
            } catch (Exception ignored) {
            }
        });
    
        Thread p2ErrThread = new Thread(() -> {
            try {
                p2.getErrorStream().transferTo(System.err);
            } catch (Exception ignored) {
            }
        });
    
        pipeThread.start();
        p1ErrThread.start();
        p2OutThread.start();
        p2ErrThread.start();
    
        // Wait for consumer first
        p2.waitFor();
    
        // Consumer exited (e.g. head -n 5)
        // Stop producer if still alive
        if (p1.isAlive()) {
            p1.destroy();
        }
    
        p1.waitFor();
    
        pipeThread.join();
        p1ErrThread.join();
        p2OutThread.join();
        p2ErrThread.join();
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
