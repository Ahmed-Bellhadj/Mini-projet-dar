param([string]$Maven="mvn")
& $Maven exec:java -Dexec.mainClass=com.campusflow.server.ServerApplication
