package example;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;
import com.opencsv.exceptions.CsvValidationException;

public class DataProcessor {

	public static void main(String[] args) {
		String inputFolder = "inputfile/";
		String outputFolder = "outputfile/";

		try {
			Files.createDirectories(Paths.get(outputFolder));

			// Automatically process all .csv files in inputFolder
			try (Stream<Path> files = Files.list(Paths.get(inputFolder))) {
				files.filter(file -> file.toString().endsWith(".csv")).forEach(file -> {
					String fileName = file.getFileName().toString();
					String inputFilePath = inputFolder + fileName;
					String outputFileName = fileName.replace(".csv", "_processed.csv");
					String outputFilePath = outputFolder + outputFileName;

					try {
						processCSV(inputFilePath, outputFilePath);
						System.out.println("✅ Processed: " + fileName);
					} catch (Exception e) {
						System.err.println("❌ Failed to process " + fileName + ": " + e.getMessage());
					}
				});
			}

		} catch (IOException e) {
			System.err.println("❌ Error: " + e.getMessage());
		}
	}

	public static void processCSV(String inputFile, String outputFile) throws IOException, CsvValidationException {
		try (Reader reader = Files.newBufferedReader(Paths.get(inputFile));
				CSVReader csvReader = new CSVReader(reader);
				Writer writer = Files.newBufferedWriter(Paths.get(outputFile));
				CSVWriter csvWriter = new CSVWriter(writer, CSVWriter.DEFAULT_SEPARATOR, CSVWriter.NO_QUOTE_CHARACTER,
						CSVWriter.DEFAULT_ESCAPE_CHARACTER, CSVWriter.DEFAULT_LINE_END)) {
			String[] header = csvReader.readNext();
			if (header != null) {
				csvWriter.writeNext(header);
			}

			String[] line;
			while ((line = csvReader.readNext()) != null) {
				if (line.length < 10) {
					System.err.println("⚠️ Skipping row: " + Arrays.toString(line));
					continue;
				}

				line[8] = convertViewsToNumber(line[8]);
				line[9] = convertDateToDays(line[9]);

				csvWriter.writeNext(line);
			}
		}
	}

	public static String convertViewsToNumber(String viewsStr) {
		if (viewsStr == null || viewsStr.isEmpty())
			return "0";

		viewsStr = viewsStr.toLowerCase().replace(" views", "").trim();

		try {
			if (viewsStr.endsWith("k")) {
				return String.valueOf(Math.round(Double.parseDouble(viewsStr.replace("k", "")) * 1_000));
			} else if (viewsStr.endsWith("m")) {
				return String.valueOf(Math.round(Double.parseDouble(viewsStr.replace("m", "")) * 1_000_000));
			} else if (viewsStr.endsWith("b")) {
				return String.valueOf(Math.round(Double.parseDouble(viewsStr.replace("b", "")) * 1_000_000_000));
			} else {
				return viewsStr.replaceAll(",", "").trim();
			}
		} catch (NumberFormatException e) {
			return "0";
		}
	}

	public static String convertDateToDays(String dateStr) {
		if (dateStr == null || dateStr.isEmpty())
			return "0";

		dateStr = dateStr.toLowerCase().replace("ago", "").trim();

		Pattern pattern = Pattern.compile("(\\d+)\\s+(second|minute|hour|day|week|month|year)s?");
		Matcher matcher = pattern.matcher(dateStr);

		int days = 0;
		if (matcher.find()) {
			int value = Integer.parseInt(matcher.group(1));
			String unit = matcher.group(2);

			switch (unit) {
			case "second":
			case "minute":
			case "hour":
				days = 0;
				break;
			case "day":
				days = value;
				break;
			case "week":
				days = value * 7;
				break;
			case "month":
				days = value * 30;
				break;
			case "year":
				days = value * 365;
				break;
			}
		}

		return String.valueOf(days);
	}
}
