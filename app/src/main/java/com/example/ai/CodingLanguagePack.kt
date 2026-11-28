package com.example.ai

import com.example.data.local.MindConceptEntity
import java.util.Locale

data class CodingLanguageProfile(
    val id: String,
    val name: String,
    val exactTriggers: List<String>,
    val contextTriggers: List<String>,
    val summaryHinglish: String,
    val summaryEn: String,
    val syntaxExample: String,
    val bestFor: String,
    val tip: String
)

object CodingLanguagePack {

    val languages: List<CodingLanguageProfile> = listOf(
        CodingLanguageProfile(
            id = "lang_python",
            name = "Python",
            exactTriggers = listOf("python", "django", "flask", "fastapi", "pandas", "numpy"),
            contextTriggers = listOf("py"),
            summaryHinglish = "Python ek high-level, beginner-friendly aur sabse popular coding language hai jo AI, Machine Learning, Data Science, Automation aur Web backends me use hoti hai.",
            summaryEn = "Python is a high-level, readable language widely used in AI, machine learning, data science, automation, and web backends.",
            syntaxExample = "def greet(name):\n    return f\"Hello {name}!\"\nprint(greet(\"Jitendra\"))",
            bestFor = "AI/ML, Data Science, FastAPI/Django Backends, Scripting",
            tip = "Virtual environment (venv) aur type hints use karne se large Python projects bug-free rehte hain."
        ),
        CodingLanguageProfile(
            id = "lang_javascript",
            name = "JavaScript",
            exactTriggers = listOf("javascript", "ecmascript", "nodejs", "node.js", "express"),
            contextTriggers = listOf("js", "node"),
            summaryHinglish = "JavaScript web browsers ki primary language hai jo websites ko interactive banati hai aur Node.js ke zariye server backend par bhi chalti hai.",
            summaryEn = "JavaScript powers interactive web pages in the browser and server-side applications via Node.js.",
            syntaxExample = "const greet = (name) => `Hello ${'$'}{name}!`;\nconsole.log(greet('MAIM'));",
            bestFor = "Web Frontend, Node.js APIs, Full-Stack Apps",
            tip = "Hamesha var ke bajay const/let aur callbacks ke bajay async/await use karein."
        ),
        CodingLanguageProfile(
            id = "lang_typescript",
            name = "TypeScript",
            exactTriggers = listOf("typescript", "tsx"),
            contextTriggers = listOf("ts"),
            summaryHinglish = "TypeScript JavaScript ka strongly-typed superset hai jo compile time par hi type errors pakad leta hai, jisse bade web apps reliable bante hain.",
            summaryEn = "TypeScript adds static types to JavaScript, catching bugs at compile time in large frontend and backend codebases.",
            syntaxExample = "interface User { name: string; role: 'admin' | 'user'; }\nconst owner: User = { name: 'Jitendra', role: 'admin' };",
            bestFor = "Enterprise React/Angular/Next.js Apps, Scalable Node APIs",
            tip = "tsconfig me strict: true enable rakhne se null/undefined crashes ruk jaate hain."
        ),
        CodingLanguageProfile(
            id = "lang_kotlin",
            name = "Kotlin",
            exactTriggers = listOf("kotlin", "coroutines", "jetpack compose"),
            contextTriggers = listOf("kt", "compose"),
            summaryHinglish = "Kotlin Android ki official modern language hai jo null-safety, concise syntax, Coroutines aur Jetpack Compose ke saath super-fast apps banati hai.",
            summaryEn = "Kotlin is Google's preferred language for Android with null safety, coroutines, and Jetpack Compose.",
            syntaxExample = "fun greet(owner: String = \"Jitendra\"): String {\n    return \"Namaste ${'$'}owner!\"\n}",
            bestFor = "Android Apps, Jetpack Compose UI, Ktor Backends, KMP",
            tip = "Async network aur database work ke liye suspend functions aur StateFlow use karein."
        ),
        CodingLanguageProfile(
            id = "lang_java",
            name = "Java",
            exactTriggers = listOf("java", "springboot", "spring boot", "jvm"),
            contextTriggers = listOf("spring"),
            summaryHinglish = "Java ek battle-tested object-oriented language hai jo JVM par 'Write Once, Run Anywhere' chalti hai aur banking/enterprise servers me king hai.",
            summaryEn = "Java is a robust object-oriented JVM language powering enterprise backends, Spring Boot microservices, and legacy Android.",
            syntaxExample = "public class Main {\n  public static void main(String[] args) {\n    System.out.println(\"Hello Java\");\n  }\n}",
            bestFor = "Enterprise Backends, Spring Boot, Microservices, Big Data",
            tip = "Modern Java (17/21) me records, var aur Virtual Threads code ko kaafi clean bana dete hain."
        ),
        CodingLanguageProfile(
            id = "lang_c",
            name = "C",
            exactTriggers = listOf("c language", "c programming", "clang", "gcc"),
            contextTriggers = listOf("c"),
            summaryHinglish = "C sabse foundational systems programming language hai jo direct memory pointers aur ultra-fast speed deti hai — Linux kernel aur embedded chips isi me likhe hain.",
            summaryEn = "C is a foundational low-level systems language giving direct memory access for kernels, compilers, and embedded firmware.",
            syntaxExample = "#include <stdio.h>\nint main() {\n    printf(\"Hello C!\\n\");\n    return 0;\n}",
            bestFor = "Operating Systems, Embedded Systems, IoT, Compilers",
            tip = "Malloc ke baad hamesha free() karein aur array bounds check karein taaki buffer overflow na ho."
        ),
        CodingLanguageProfile(
            id = "lang_cpp",
            name = "C++",
            exactTriggers = listOf("c++", "cpp", "cplusplus", "stl"),
            contextTriggers = emptyList(),
            summaryHinglish = "C++ C ka object-oriented aur high-performance extension hai jo Game Engines (Unreal), Browsers, Trading Systems aur Competitive Programming me top par hai.",
            summaryEn = "C++ combines low-level hardware control with OOP and templates for game engines, real-time systems, and competitive coding.",
            syntaxExample = "#include <iostream>\nint main() {\n    std::cout << \"Hello C++\" << std::endl;\n}",
            bestFor = "AAA Games, High-Frequency Trading, Robotics, Competitive Coding",
            tip = "Raw pointers ke bajay modern C++ smart pointers (unique_ptr, shared_ptr) aur std::vector use karein."
        ),
        CodingLanguageProfile(
            id = "lang_csharp",
            name = "C#",
            exactTriggers = listOf("c#", "csharp", "dotnet", ".net", "asp.net", "unity"),
            contextTriggers = emptyList(),
            summaryHinglish = "C# Microsoft ki powerful object-oriented language hai jo .NET web APIs, Windows desktop software aur Unity game development me bahut popular hai.",
            summaryEn = "C# is Microsoft's modern language used across .NET web APIs, desktop apps, and Unity 3D/2D game development.",
            syntaxExample = "using System;\nConsole.WriteLine(\"Hello C# & .NET!\");",
            bestFor = "Unity Games, ASP.NET Core Web APIs, Windows Desktop Apps",
            tip = "LINQ queries aur async/await se C# me data processing bahut readable ho jati hai."
        ),
        CodingLanguageProfile(
            id = "lang_go",
            name = "Go (Golang)",
            exactTriggers = listOf("golang", "go language", "go lang", "goroutine"),
            contextTriggers = listOf("go"),
            summaryHinglish = "Go (Golang) Google ki fast, compiled aur simple language hai jo built-in goroutines ki wajah se Cloud servers, Docker, Kubernetes aur Microservices ke liye best hai.",
            summaryEn = "Go is Google's fast compiled language built for cloud microservices, Kubernetes, Docker, and high-concurrency networking.",
            syntaxExample = "package main\nimport \"fmt\"\nfunc main() { fmt.Println(\"Hello Go!\") }",
            bestFor = "Cloud Microservices, DevOps CLI Tools, High-Traffic APIs",
            tip = "Errors ko ignore na karein aur goroutines ko sync karne ke liye channels ya WaitGroup use karein."
        ),
        CodingLanguageProfile(
            id = "lang_rust",
            name = "Rust",
            exactTriggers = listOf("rust", "rustlang", "cargo", "borrow checker"),
            contextTriggers = emptyList(),
            summaryHinglish = "Rust bina garbage collector ke memory safety aur C++ jaisi blazing speed deti hai — OS components, WebAssembly aur high-security backends ke liye favourite hai.",
            summaryEn = "Rust delivers memory safety without garbage collection alongside C++-grade speed for systems, WebAssembly, and secure services.",
            syntaxExample = "fn main() {\n    let owner = \"Jitendra\";\n    println!(\"Hello from Rust, {}!\", owner);\n}",
            bestFor = "Systems Software, WebAssembly, Blockchain Nodes, Fast CLIs",
            tip = "Ownership aur Borrowing rules ko samajhne ke baad Rust runtime crashes lagbhag zero ho jaate hain."
        ),
        CodingLanguageProfile(
            id = "lang_swift",
            name = "Swift",
            exactTriggers = listOf("swift", "swiftui", "xcode"),
            contextTriggers = listOf("ios"),
            summaryHinglish = "Swift Apple ki fast aur safe programming language hai jo iPhone (iOS), iPad, Mac aur Apple Watch apps banane ke liye use hoti hai.",
            summaryEn = "Swift is Apple's modern, type-safe language for building iOS, iPadOS, macOS, and watchOS applications.",
            syntaxExample = "let appName = \"MAIM AI\"\nprint(\"Running on \\(appName)\")",
            bestFor = "iOS / macOS Apps, SwiftUI Interfaces",
            tip = "Optionals ko safely unwrap karne ke liye guard let aur if let ka use karein."
        ),
        CodingLanguageProfile(
            id = "lang_dart",
            name = "Dart (Flutter)",
            exactTriggers = listOf("dart", "flutter"),
            contextTriggers = emptyList(),
            summaryHinglish = "Dart Google ki UI-optimized language hai jo Flutter framework ke saath ek hi codebase se Android, iOS, Web aur Desktop apps banati hai.",
            summaryEn = "Dart powers the Flutter framework for building cross-platform mobile, web, and desktop UIs from one codebase.",
            syntaxExample = "void main() {\n  final app = 'Flutter + Dart';\n  print('Ready: ${'$'}app');\n}",
            bestFor = "Cross-Platform Android & iOS Apps with Flutter",
            tip = "Hot Reload aur const Widgets use karne se Flutter UI 60fps smooth rehta hai."
        ),
        CodingLanguageProfile(
            id = "lang_php",
            name = "PHP",
            exactTriggers = listOf("php", "laravel", "wordpress"),
            contextTriggers = emptyList(),
            summaryHinglish = "PHP duniya ki sabse zyada deploy hone wali server-side web language hai jo Laravel framework aur WordPress websites ko power deti hai.",
            summaryEn = "PHP is a widely deployed server-side web scripting language powering Laravel applications and WordPress.",
            syntaxExample = "<?php\necho \"Hello PHP 8!\";\n?>",
            bestFor = "Laravel Web Apps, CMS Platforms, REST Backends",
            tip = "SQL queries ke liye hamesha PDO prepared statements use karein taaki SQL injection na ho."
        ),
        CodingLanguageProfile(
            id = "lang_ruby",
            name = "Ruby",
            exactTriggers = listOf("ruby", "ruby on rails", "rails"),
            contextTriggers = emptyList(),
            summaryHinglish = "Ruby apni clean, human-like syntax aur Ruby on Rails framework ke liye mashhoor hai jo startups ke MVP web apps super fast banata hai.",
            summaryEn = "Ruby is loved for its expressive syntax and the Ruby on Rails framework for rapid full-stack web development.",
            syntaxExample = "def greet(name)\n  puts \"Hello, #{name}!\"\nend\ngreet('Jitendra')",
            bestFor = "Rapid Web MVPs, SaaS Backends with Rails",
            tip = "Rails conventions follow karne se boilerplate code aadha ho jata hai."
        ),
        CodingLanguageProfile(
            id = "lang_sql",
            name = "SQL",
            exactTriggers = listOf("sql", "mysql", "postgresql", "postgres", "sqlite", "rdbms"),
            contextTriggers = listOf("query", "join", "database"),
            summaryHinglish = "SQL (Structured Query Language) databases me data store, search, filter aur join karne ki universal language hai — PostgreSQL, MySQL aur Android Room sab isi par chalte hain.",
            summaryEn = "SQL is the universal language for querying, joining, and managing relational databases like PostgreSQL, MySQL, and SQLite.",
            syntaxExample = "SELECT name, role FROM users\nWHERE role = 'ADMIN' ORDER BY name ASC;",
            bestFor = "Relational Databases, Analytics, Data Warehouses",
            tip = "User input ko kabhi direct string me na jodein — hamesha parameterized queries use karein."
        ),
        CodingLanguageProfile(
            id = "lang_html",
            name = "HTML5",
            exactTriggers = listOf("html", "html5"),
            contextTriggers = emptyList(),
            summaryHinglish = "HTML5 har webpage ka structural skeleton banata hai — headings, buttons, forms, video aur semantic sections isi se define hote hain.",
            summaryEn = "HTML5 defines the semantic structure and accessible content of every page on the World Wide Web.",
            syntaxExample = "<main>\n  <h1>MAIM Hub</h1>\n  <button type=\"button\">Launch</button>\n</main>",
            bestFor = "Web Page Structure, Forms, Accessibility, SEO",
            tip = "Div ke bajay semantic tags (<header>, <main>, <article>, <button>) use karne se SEO aur accessibility improve hoti hai."
        ),
        CodingLanguageProfile(
            id = "lang_css",
            name = "CSS3",
            exactTriggers = listOf("css", "css3", "flexbox", "tailwind", "scss", "sass"),
            contextTriggers = emptyList(),
            summaryHinglish = "CSS3 websites ka design, colors, responsive layout (Flexbox & Grid) aur smooth animations control karta hai.",
            summaryEn = "CSS3 styles web interfaces with Flexbox, Grid layouts, responsive media queries, and animations.",
            syntaxExample = ".card {\n  display: flex;\n  gap: 12px;\n  border-radius: 12px;\n}",
            bestFor = "Responsive Web Styling, Animations, Design Systems",
            tip = "Layout positioning ke liye Flexbox (1D) aur CSS Grid (2D) use karein."
        ),
        CodingLanguageProfile(
            id = "lang_react",
            name = "React / JSX",
            exactTriggers = listOf("react", "reactjs", "jsx", "nextjs", "next.js"),
            contextTriggers = emptyList(),
            summaryHinglish = "React component-based UI library hai jo Virtual DOM aur Hooks (useState, useEffect) ke saath modern Single-Page aur Next.js web apps banati hai.",
            summaryEn = "React is the leading component-based UI library using JSX, hooks, and Next.js for modern web applications.",
            syntaxExample = "function Welcome({ owner }) {\n  return <h1>Welcome {owner}</h1>;\n}",
            bestFor = "Modern Web Apps, Dashboards, Next.js Full-Stack",
            tip = "State ko immutable rakhein aur list items par unique key prop zaroor lagayein."
        ),
        CodingLanguageProfile(
            id = "lang_bash",
            name = "Bash / Shell",
            exactTriggers = listOf("bash", "shell script", "zsh", "linux script"),
            contextTriggers = listOf("shell", "sh"),
            summaryHinglish = "Bash Linux aur macOS terminal ki automation scripting language hai jisse server deployments, file batch jobs aur DevOps pipelines automate hote hain.",
            summaryEn = "Bash is the standard Unix/Linux shell scripting language for server automation, CI/CD, and system administration.",
            syntaxExample = "#!/usr/bin/env bash\necho \"System check complete for $(whoami)\"",
            bestFor = "Linux Automation, DevOps CI/CD, Server Management",
            tip = "Script ke top par 'set -euo pipefail' rakhne se silent failures ruk jaate hain."
        ),
        CodingLanguageProfile(
            id = "lang_powershell",
            name = "PowerShell",
            exactTriggers = listOf("powershell", "ps1"),
            contextTriggers = emptyList(),
            summaryHinglish = "PowerShell Microsoft ki object-oriented shell scripting language hai jo Windows systems, Active Directory aur Azure cloud ko automate karti hai.",
            summaryEn = "PowerShell is a cross-platform task automation shell passing full .NET objects for Windows and Azure administration.",
            syntaxExample = "Get-Process | Sort-Object CPU -Descending | Select-Object -First 5",
            bestFor = "Windows Administration, Azure Cloud Automation",
            tip = "Verb-Noun naming pattern (jaise Get-Item, Set-Location) se commands yaad rakhna aasan hota hai."
        ),
        CodingLanguageProfile(
            id = "lang_r",
            name = "R",
            exactTriggers = listOf("r language", "r programming", "rstudio", "ggplot"),
            contextTriggers = listOf("r"),
            summaryHinglish = "R statistical computing, data visualization aur research analytics ke liye banayi gayi language hai.",
            summaryEn = "R is a specialized programming language for statistical analysis, academic research, and ggplot2 data visualization.",
            syntaxExample = "scores <- c(88, 92, 95)\nmean(scores)",
            bestFor = "Statistics, Bioinformatics, Data Visualization",
            tip = "Data manipulation ke liye dplyr aur charts ke liye ggplot2 packages sabse best hain."
        ),
        CodingLanguageProfile(
            id = "lang_matlab",
            name = "MATLAB",
            exactTriggers = listOf("matlab", "simulink"),
            contextTriggers = emptyList(),
            summaryHinglish = "MATLAB matrix math, signal processing, control systems aur engineering simulations ke liye duniya bhar me use hoti hai.",
            summaryEn = "MATLAB is an engineering platform for matrix math, signal processing, control systems, and Simulink modeling.",
            syntaxExample = "x = 0:0.1:2*pi;\ny = sin(x);\nplot(x, y)",
            bestFor = "Engineering Simulations, Signal/Image Processing",
            tip = "Loops ke bajay vectorized matrix operations use karne se MATLAB code 10x fast chalta hai."
        ),
        CodingLanguageProfile(
            id = "lang_scala",
            name = "Scala",
            exactTriggers = listOf("scala", "apache spark", "akka"),
            contextTriggers = listOf("spark"),
            summaryHinglish = "Scala JVM par OOP aur Functional Programming ko combine karti hai aur Apache Spark Big Data pipelines ki core language hai.",
            summaryEn = "Scala blends object-oriented and functional programming on the JVM, widely powering Apache Spark big-data pipelines.",
            syntaxExample = "val nums = List(1, 2, 3)\nprintln(nums.map(_ * 2))",
            bestFor = "Apache Spark Big Data, Distributed Backends",
            tip = "Immutable vals aur case classes use karne se concurrent Spark jobs safe rehti hain."
        ),
        CodingLanguageProfile(
            id = "lang_perl",
            name = "Perl",
            exactTriggers = listOf("perl"),
            contextTriggers = emptyList(),
            summaryHinglish = "Perl text processing, regular expressions aur Unix system administration ke liye classic aur tez scripting language hai.",
            summaryEn = "Perl is a classic scripting language renowned for regex power, text parsing, and Unix system utilities.",
            syntaxExample = "use strict;\nprint \"Hello Perl!\\n\";",
            bestFor = "Regex Text Parsing, Legacy Unix Scripts, Bioinformatics",
            tip = "Hamesha 'use strict;' aur 'use warnings;' top par lagayein."
        ),
        CodingLanguageProfile(
            id = "lang_lua",
            name = "Lua",
            exactTriggers = listOf("lua", "roblox", "neovim"),
            contextTriggers = emptyList(),
            summaryHinglish = "Lua ek lightweight aur embeddable scripting language hai jo Roblox games, Neovim config aur game AI scripts me use hoti hai.",
            summaryEn = "Lua is an ultra-lightweight embeddable scripting language powering Roblox Studio, game modding, and Neovim.",
            syntaxExample = "local function greet(name)\n  print(\"Hello \" .. name)\nend\ngreet(\"MAIM\")",
            bestFor = "Roblox Scripting, Embedded Game Logic, Neovim Plugins",
            tip = "Lua me arrays 1-indexed hote hain aur 'local' variables performance badhate hain."
        ),
        CodingLanguageProfile(
            id = "lang_haskell",
            name = "Haskell",
            exactTriggers = listOf("haskell", "ghci", "monad"),
            contextTriggers = emptyList(),
            summaryHinglish = "Haskell ek purely functional programming language hai jisme strong static types aur immutable functions hote hain — compilers aur fintech me use hoti hai.",
            summaryEn = "Haskell is a purely functional language with lazy evaluation and strong type inference used in compilers and fintech.",
            syntaxExample = "doubleList :: [Int] -> [Int]\ndoubleList xs = map (*2) xs",
            bestFor = "Compilers, Formal Verification, Financial Modeling",
            tip = "Pure functions aur type signatures pehle likhne se logic bugs turant pakad me aate hain."
        ),
        CodingLanguageProfile(
            id = "lang_elixir",
            name = "Elixir",
            exactTriggers = listOf("elixir", "erlang", "phoenix"),
            contextTriggers = emptyList(),
            summaryHinglish = "Elixir Erlang VM par chalti hai aur fault-tolerant real-time chat servers, IoT aur scalable Phoenix web backends banati hai.",
            summaryEn = "Elixir runs on the Erlang BEAM VM for fault-tolerant, low-latency real-time APIs and Phoenix web apps.",
            syntaxExample = "\"maim\" |> String.upcase() |> IO.puts()",
            bestFor = "Real-time Chat Servers, Fault-Tolerant Distributed Systems",
            tip = "Pipe operator (|>) se data transformations ko step-by-step padhna bahut aasan hota hai."
        ),
        CodingLanguageProfile(
            id = "lang_solidity",
            name = "Solidity",
            exactTriggers = listOf("solidity", "smart contract", "ethereum", "web3"),
            contextTriggers = emptyList(),
            summaryHinglish = "Solidity Ethereum aur EVM blockchains par Smart Contracts aur decentralized Web3 apps likhne ki main coding language hai.",
            summaryEn = "Solidity is the primary smart-contract language for Ethereum and EVM-compatible decentralized applications.",
            syntaxExample = "// SPDX-License-Identifier: MIT\npragma solidity ^0.8.20;\ncontract Hello { string public msgText = \"Hi\"; }",
            bestFor = "Smart Contracts, DeFi, EVM Blockchain Tokens",
            tip = "Checks-Effects-Interactions pattern follow karein taaki reentrancy attacks na hon."
        ),
        CodingLanguageProfile(
            id = "lang_graphql",
            name = "GraphQL",
            exactTriggers = listOf("graphql", "gql", "apollo"),
            contextTriggers = emptyList(),
            summaryHinglish = "GraphQL ek modern API query language hai jisme client sirf wahi exact fields maang sakta hai jo use chahiye — over-fetching khatam hoti hai.",
            summaryEn = "GraphQL is a strongly-typed API query language letting clients request the exact fields they need in one round-trip.",
            syntaxExample = "query {\n  owner { name stage xp }\n}",
            bestFor = "Flexible Mobile/Web APIs, Data Aggregation",
            tip = "Query depth limit aur DataLoader caching lagane se N+1 database queries bach jaati hain."
        ),
        CodingLanguageProfile(
            id = "lang_julia",
            name = "Julia",
            exactTriggers = listOf("julia", "julialang"),
            contextTriggers = emptyList(),
            summaryHinglish = "Julia scientific computing aur numerical AI research me Python jaisi simplicity aur C jaisi speed ek saath deti hai.",
            summaryEn = "Julia combines Python-like syntax with near-C compiled speed for numerical simulation and scientific AI.",
            syntaxExample = "f(x) = x^2 + 1\nprintln(f(5))",
            bestFor = "Scientific Computing, Physics/Math Modeling, High-Speed ML",
            tip = "Multiple dispatch aur type-stable functions likhne se Julia maximum JIT speed deta hai."
        ),
        CodingLanguageProfile(
            id = "lang_groovy",
            name = "Groovy",
            exactTriggers = listOf("groovy", "gradle", "jenkinsfile"),
            contextTriggers = emptyList(),
            summaryHinglish = "Groovy ek flexible JVM scripting language hai jo Jenkins CI/CD pipelines aur classic Gradle build scripts me use hoti hai.",
            summaryEn = "Groovy is a dynamic JVM scripting language widely used in Jenkins CI/CD pipelines and Gradle builds.",
            syntaxExample = "def langs = ['Kotlin', 'Java', 'Groovy']\nlangs.each { println it }",
            bestFor = "Jenkins Pipelines, Gradle Build Scripts, JVM Testing",
            tip = "Naye Android projects me Kotlin DSL (.gradle.kts) Groovy ki jagah type-safety deta hai."
        ),
        CodingLanguageProfile(
            id = "lang_assembly",
            name = "Assembly",
            exactTriggers = listOf("assembly", "x86", "arm64", "nasm"),
            contextTriggers = listOf("asm"),
            summaryHinglish = "Assembly hardware ke bilkul kareeb low-level language hai jo CPU registers aur machine instructions ko seedhe control karti hai.",
            summaryEn = "Assembly maps human-readable mnemonics directly to CPU machine instructions and hardware registers.",
            syntaxExample = "MOV R0, #42\nADD R0, R0, #8",
            bestFor = "Bootloaders, Firmware, Reverse Engineering, Ultra-Critical Loops",
            tip = "Register conventions aur stack alignment (x86/ARM64 ABI) dhyan se preserve karein."
        )
    )

    fun answerCodingQuery(
        rawQuery: String,
        detectedLang: String,
        honorific: String
    ): String? {
        val clean = rawQuery.trim()
        val lower = clean.lowercase(Locale.ROOT)
        val hasCodingContext = lower.contains("code") || lower.contains("coding") ||
            lower.contains("program") || lower.contains("language") ||
            lower.contains("syntax") || lower.contains("example") ||
            lower.contains("hello world") || lower.contains("debug") ||
            lower.contains("error") || lower.contains("script") ||
            lower.contains("function") || lower.contains("kya hai") ||
            lower.contains("batao") || lower.contains("sikhao") ||
            lower.contains("kaise") || lower.contains("vs")

        // 1. Requesting full list of supported coding languages
        if ((lower.contains("all") || lower.contains("sabhi") || lower.contains("kitni") ||
                lower.contains("list") || lower.contains("kaun") || lower.contains("popular")) &&
            (lower.contains("coding") || lower.contains("programming") || lower.contains("language"))
        ) {
            val allNames = languages.joinToString(", ") { it.name }
            return when (detectedLang) {
                "hi" -> "$honorific, मेरे अंदर ${languages.size} लोकप्रिय कोडिंग और स्क्रिप्टिंग भाषाएँ बिल्ट-इन हैं: $allNames। किसी भी भाषा का नाम बोलकर उसका सिंटैक्स और गाइड पूछें।"
                "hinglish" -> "$honorific, mere built-in mind me ${languages.size} popular coding languages add ho chuki hain: $allNames. Aap kisi bhi language ka naam lekar uska code example, use-case ya tip pooch sakte hain!"
                else -> "$honorific, I have ${languages.size} popular programming & query languages built in: $allNames. Ask me about any language for syntax, use cases, or tips."
            }
        }

        // 2. Compare two languages ("X vs Y")
        if (lower.contains(" vs ") || lower.contains("difference between")) {
            val matchedMany = findMatchingLanguages(lower, hasCodingContext = true)
            if (matchedMany.size >= 2) {
                val a = matchedMany[0]
                val b = matchedMany[1]
                return if (detectedLang == "en") {
                    "$honorific, ${a.name} vs ${b.name}: ${a.name} excels at ${a.bestFor}, whereas ${b.name} excels at ${b.bestFor}. Pick ${a.name} if you need ${a.bestFor.split(",").first().trim()}, or ${b.name} for ${b.bestFor.split(",").first().trim()}."
                } else {
                    "$honorific, ${a.name} vs ${b.name}: ${a.name} best hai ${a.bestFor} ke liye, jabki ${b.name} best hai ${b.bestFor} ke liye. Dono ke built-in examples mere Code Copilot me ready hain!"
                }
            }
        }

        // 3. Single specific language match
        val matched = findMatchingLanguages(lower, hasCodingContext).firstOrNull() ?: return null
        val summary = if (detectedLang == "en") matched.summaryEn else matched.summaryHinglish
        val wantsSyntax = lower.contains("syntax") || lower.contains("example") ||
            lower.contains("code") || lower.contains("hello") ||
            lower.contains("program") || lower.contains("likh") || lower.contains("script")

        return if (wantsSyntax) {
            "$honorific, $summary Best for: ${matched.bestFor}. Example:\n${matched.syntaxExample}\nPro Tip: ${matched.tip}"
        } else {
            "$honorific, $summary Best for: ${matched.bestFor}. Quick Example:\n${matched.syntaxExample}\nTip: ${matched.tip}"
        }
    }

    private fun findMatchingLanguages(
        lower: String,
        hasCodingContext: Boolean
    ): List<CodingLanguageProfile> {
        val matches = mutableListOf<CodingLanguageProfile>()
        for (lang in languages) {
            val exactHit = lang.exactTriggers.any { trig ->
                if (trig.length <= 3 && trig.all { it.isLetterOrDigit() }) {
                    Regex("\\b${Regex.escape(trig)}\\b").containsMatchIn(lower)
                } else {
                    lower.contains(trig)
                }
            }
            val contextHit = hasCodingContext && lang.contextTriggers.any { trig ->
                Regex("\\b${Regex.escape(trig)}\\b").containsMatchIn(lower)
            }
            if (exactHit || contextHit) {
                matches += lang
            }
        }
        return matches
    }

    fun buildKnowledgeNodes(now: Long): List<MindConceptEntity> {
        return languages.map { lang ->
            val triggers = (listOf(lang.name.lowercase(Locale.ROOT)) + lang.exactTriggers)
                .distinct()
                .joinToString(" ")
            MindConceptEntity(
                conceptId = "seed_${lang.id}",
                topic = "${lang.name} Coding",
                triggerKeywords = "$triggers code syntax programming example",
                responseKnowledge = "${lang.summaryHinglish} Best for: ${lang.bestFor}. Tip: ${lang.tip}",
                category = "WORLD_KNOWLEDGE",
                language = "hinglish",
                synapticWeight = 2.2f,
                reinforcementCount = 1,
                source = "SEED_CORE",
                createdAt = now,
                updatedAt = now
            )
        }
    }
}
