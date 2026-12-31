dependencies {
    implementation(project(":shared-kernel"))
    implementation(project(":module-account"))
    implementation("org.springframework.boot:spring-boot-starter-mail")
    implementation("org.springframework:spring-tx")
    implementation("org.thymeleaf:thymeleaf")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("com.icegreen:greenmail-junit5:2.1.3")
}
