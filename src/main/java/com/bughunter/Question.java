package com.bughunter;

import java.util.List;
import java.util.Map;

public record Question(List<String> lines, int bug, String why) {
    private static Question q(int bug, String why, String... lines) {
        return new Question(List.of(lines), bug, why);
    }

    private static final List<Question> JAVA = List.of(
        q(1, "<= runs past the last index. Use <.",
            "int[] a = {1, 2, 3};", "for (int i = 0; i <= a.length; i++)", "    System.out.println(a[i]);"),
        q(2, "== compares references. Use equals().",
            "String a = new String(\"java\");", "String b = \"java\";", "if (a == b) start();"),
        q(1, "Integer division gives 2, not 2.5.",
            "int total = 5, count = 2;", "double avg = total / count;", "System.out.println(avg);"),
        q(2, "Removing inside for-each breaks the iteration. Use removeIf.",
            "var list = new ArrayList<>(List.of(1, 2, 3));", "for (Integer n : list) {", "    list.remove(n);", "}"),
        q(0, "List.of is immutable, so add() throws.",
            "List<String> names = List.of(\"A\");", "names.add(\"B\");", "System.out.println(names);"),
        q(1, "Strings are immutable. The result is thrown away.",
            "String s = \"hello\";", "s.toUpperCase();", "System.out.println(s); // wants HELLO"),
        q(2, "Without break, case 1 falls through to case 2.",
            "switch (x) {", "  case 1:", "    pay();", "  case 2: refund(); break;", "}"),
        q(1, "Unboxing a null Integer throws NullPointerException.",
            "Map<String,Integer> m = new HashMap<>();", "int age = m.get(\"Ravi\");", "System.out.println(age);"),
        q(0, "int overflows before it is widened to long. Use 1000L.",
            "long ms = 1000 * 60 * 60 * 24 * 30;", "System.out.println(ms);"),
        q(1, "The semicolon ends the if, so the block always runs.",
            "int hp = 50;", "if (hp <= 0);", "{ gameOver(); }"),
        q(1, "nextInt(6) gives 0 to 5. Add 1 for a die.",
            "Random r = new Random();", "int die = r.nextInt(6); // wants 1 to 6"),
        q(1, "A local variable must be set before use.",
            "int sum;", "for (int x : nums) sum += x;"),
        q(2, "i-- never reaches the limit, so the loop runs far too long. Use i++.",
            "int n = 5;", "// count upwards", "for (int i = 0; i < n; i--) {", "    print(i);", "}"),
        q(0, "0.1 + 0.2 is not exactly 0.3. Use BigDecimal for money.",
            "if (0.1 + 0.2 == 0.3) {", "    pay();", "}"),
        q(1, "charAt(5) is past the end of a 5-letter string.",
            "String s = \"hello\";", "char last = s.charAt(s.length());"),
        q(1, "concat() returns a new String, and it is thrown away.",
            "String s = \"Hi\";", "s.concat(\" all\");", "System.out.println(s); // wants Hi all"),
        q(1, "Arrays.asList has a fixed size, so add() throws.",
            "var list = Arrays.asList(1, 2);", "list.add(3);"),
        q(1, "Calling a method on null throws NullPointerException.",
            "String name = null;", "int n = name.length();")
    );

    private static final List<Question> PYTHON = List.of(
        q(0, "A default list is shared between calls. Use None.",
            "def add(x, items=[]):", "    items.append(x)", "    return items"),
        q(1, "range(1, ...) skips the first item. Start at 0.",
            "a = [4, 5, 6]", "for i in range(1, len(a)):  # print all", "    print(a[i])"),
        q(1, "input() returns text. Use int(input()).",
            "age = input('Age? ')", "next_age = age + 1", "print(next_age)"),
        q(1, "= assigns. Use == to compare.",
            "x = 5", "if x = 5:", "    print('five')"),
        q(1, "sort() returns None. Call nums.sort() alone.",
            "nums = [3, 1, 2]", "nums = nums.sort()", "print(nums[0])"),
        q(1, "Indexes run from 0 to 2.",
            "a = [1, 2, 3]", "print(a[3])"),
        q(1, "Text and numbers can't be added. Use str(age).",
            "age = 20", "print('Age: ' + age)"),
        q(2, "count is never increased, so the loop never ends.",
            "count = 0", "total = 0", "while count < 3:", "    total += 5"),
        q(1, "Both names point to the same list. Use a.copy().",
            "a = [1, 2]", "b = a  # wants a separate copy", "b.append(3)"),
        q(0, "A function definition needs a colon.",
            "def greet(name)", "    print(name)"),
        q(1, "/ gives 2.5. Use // for a whole number.",
            "items = 5", "boxes = items / 2  # wants 2"),
        q(1, "A missing key raises KeyError. Use get().",
            "ages = {'Anu': 20}", "print(ages['Ravi'])"),
        q(0, "range(5) stops at 4. Use range(1, 6).",
            "for i in range(5):  # wants 1 to 5", "    print(i)")
    );

    private static final List<Question> HTML = List.of(
        q(0, "The closing tag must be </h1>.",
            "<h1>Menu</h2>", "<p>Fresh tea</p>", "<p>Hot samosa</p>"),
        q(1, "Links use href, not url.",
            "<nav>", "  <a url=\"home.html\">Home</a>", "</nav>"),
        q(0, "It should be rel=\"stylesheet\".",
            "<link rel=\"style\" href=\"main.css\">", "<h1>Hi</h1>", "<p>Welcome</p>"),
        q(2, "Scripts load with src, not href.",
            "<body>", "  <div id=\"app\"></div>", "  <script href=\"app.js\"></script>", "</body>"),
        q(1, "Only li elements belong directly inside ul.",
            "<ul>", "  <div>Tea</div>", "</ul>"),
        q(1, "An image uses src, not href.",
            "<figure>", "  <img href=\"cat.png\" alt=\"Cat\">", "</figure>"),
        q(0, "A list item closes with </li>, not </ul>.",
            "<li>Tea</ul>", "<p>Menu ends</p>"),
        q(2, "A header cell closes with </th>.",
            "<table>", "  <tr>", "    <th>Name</td>", "  </tr>", "</table>"),
        q(1, "An id must be unique on a page.",
            "<div id=\"box\">A</div>", "<div id=\"box\">B</div>"),
        q(0, "A password field should use type=\"password\".",
            "<input type=\"text\" name=\"password\">", "<button>Log in</button>"),
        q(1, "Attribute values with spaces need quotes.",
            "<p>", "  <img src=my photo.png alt=\"Me\">", "</p>"),
        q(1, "for must match the input id, \"mail\".",
            "<input id=\"mail\" type=\"email\">", "<label for=\"email\">Email</label>"),
        q(0, "A comment starts with <!--.",
            "<!- page header -->", "<h1>Shop</h1>")
    );

    private static final List<Question> JAVASCRIPT = List.of(
        q(1, "= assigns 10. Use ===.",
            "let score = 3;", "if (score = 10) {", "  win();", "}"),
        q(1, "\"5\" + 3 makes \"53\". Convert with Number().",
            "const price = \"5\"; // from a text box", "const total = price + 3; // wants 8", "console.log(total);"),
        q(0, "var is shared, so it prints 3 three times. Use let.",
            "for (var i = 0; i < 3; i++) {", "  setTimeout(() => console.log(i), 100);", "}"),
        q(1, "sort() compares text. Use (a, b) => a - b.",
            "const n = [10, 1, 2];", "n.sort(); // wants 1, 2, 10"),
        q(1, "NaN never equals anything. Use Number.isNaN().",
            "const total = Number('abc');", "if (total === NaN) {", "  showError();", "}"),
        q(1, "A const can't be reassigned. Use let.",
            "const total = 0;", "total = total + 5;"),
        q(1, "Array indexes stop at length - 1.",
            "const a = [1, 2, 3];", "const last = a[a.length];"),
        q(1, "The function never returns the result.",
            "function add(a, b) {", "  a + b;", "}"),
        q(0, "getElementById takes the id without #.",
            "const box = document.getElementById('#box');", "box.textContent = 'Hi';"),
        q(1, "This calls save at once. Pass save without ().",
            "const button = document.querySelector('button');", "button.onclick = save(); // wants save on click"),
        q(1, "forEach returns undefined. Use map.",
            "const n = [1, 2];", "const twice = n.forEach(x => x * 2);"),
        q(1, "Objects are compared by reference, not content.",
            "const a = {id: 1}, b = {id: 1};", "if (a === b) merge();"),
        q(1, "JSON keys and strings need double quotes.",
            "// parse settings", "const s = JSON.parse(\"{'dark': true}\");")
    );

    private static final List<Question> SQL = List.of(
        q(2, "Use IS NULL to find missing values.",
            "SELECT name", "FROM users", "WHERE phone = NULL;"),
        q(1, "Without WHERE, every row is deleted.",
            "-- remove only user 5", "DELETE FROM users;"),
        q(2, "Filter groups with HAVING, not WHERE.",
            "SELECT dept, COUNT(*)", "FROM emp", "WHERE COUNT(*) > 5", "GROUP BY dept;"),
        q(2, "Wildcards need LIKE, not =.",
            "SELECT *", "FROM users", "WHERE name = '%an%';"),
        q(1, "Text values need quotes: 'Pune'.",
            "SELECT * FROM users", "WHERE city = Pune;"),
        q(2, "ORDER BY ... DESC is needed for the highest first.",
            "SELECT name, marks", "FROM students", "ORDER BY marks ASC; -- topper first"),
        q(1, "Without WHERE, every salary changes.",
            "-- raise only Ravi's pay", "UPDATE emp SET salary = 50000;"),
        q(0, "There must be no comma before FROM.",
            "SELECT name, age,", "FROM users;"),
        q(2, "A value can't be both. Use OR.",
            "SELECT *", "FROM users", "WHERE city = 'Pune' AND city = 'Delhi';"),
        q(1, "COUNT(phone) skips NULLs. Use COUNT(*).",
            "-- count every user", "SELECT COUNT(phone) FROM users;"),
        q(1, "Two columns need two values.",
            "INSERT INTO users (id, name)", "VALUES (1);"),
        q(1, "A join needs ON, or every row pairs with every row.",
            "SELECT * FROM orders", "JOIN users;"),
        q(0, "DISTINCT removes repeated cities.",
            "SELECT city FROM users; -- each city once")
    );

    public static final Map<String, List<Question>> DECKS = Map.of(
        "java", JAVA, "python", PYTHON, "html", HTML, "javascript", JAVASCRIPT, "sql", SQL);
}