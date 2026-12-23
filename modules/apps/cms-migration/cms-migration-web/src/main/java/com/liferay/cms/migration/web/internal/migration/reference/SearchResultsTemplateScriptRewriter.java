/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.reference;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.StringUtil;

import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Albert Gomes Cabral
 */
public class SearchResultsTemplateScriptRewriter {

	public SearchResultsTemplateScriptRewriter() throws Exception {
		_getSearchDocumentLocalizedValueFunction = StringUtil.read(
			SearchResultsTemplateScriptRewriter.class.getClassLoader(),
			"com/liferay/cms/migration/web/internal/migration/template" +
				"/dependencies/get_search_document_localized_value.ftl");
	}

	public Set<String> getFieldNames(String script) {
		Set<String> fieldNames = new TreeSet<>();

		for (String fieldName : _FIELD_NAMES) {
			if (script.contains(fieldName)) {
				fieldNames.add(fieldName);
			}
		}

		return fieldNames;
	}

	public Result rewrite(String script) {
		Result result = new Result();

		result._script = script;

		Set<String> fieldNames = getFieldNames(script);

		if (fieldNames.isEmpty()) {
			return result;
		}

		// The function is written with the angle bracket syntax, so adding it
		// to a template written with the square bracket syntax breaks it

		if (script.contains("[#") && !script.contains("<#")) {
			result._unsupportedFieldNames.addAll(fieldNames);

			return result;
		}

		String newScript = script;

		for (Pattern readPattern : _readPatterns) {
			Matcher matcher = readPattern.matcher(newScript);

			newScript = matcher.replaceAll(_FUNCTION_NAME + "($1, \"$2\")");
		}

		Matcher matcher = _functionCallPattern.matcher(newScript);

		result._unsupportedFieldNames.addAll(
			getFieldNames(matcher.replaceAll(StringPool.BLANK)));

		if (newScript.equals(script)) {
			return result;
		}

		if (!newScript.contains("<#function " + _FUNCTION_NAME)) {
			Matcher ftlDirectiveMatcher = _ftlDirectivePattern.matcher(
				newScript);

			int index = 0;

			if (ftlDirectiveMatcher.find()) {
				index = ftlDirectiveMatcher.end();
			}

			newScript = StringBundler.concat(
				newScript.substring(0, index),
				_getSearchDocumentLocalizedValueFunction, StringPool.NEW_LINE,
				newScript.substring(index));
		}

		result._script = newScript;

		return result;
	}

	public static class Result {

		public String getScript() {
			return _script;
		}

		public Set<String> getUnsupportedFieldNames() {
			return _unsupportedFieldNames;
		}

		private String _script;
		private final Set<String> _unsupportedFieldNames = new TreeSet<>();

	}

	private static final String[] _FIELD_NAMES = {
		"objectEntryContent", "objectEntryTitle"
	};

	private static final String _FUNCTION_NAME =
		"getSearchDocumentLocalizedValue";

	private static final String _REGEX_FIELD_NAME = StringBundler.concat(
		"[\"'](", StringUtil.merge(_FIELD_NAMES, "|"), ")[\"']");

	private static final String _REGEX_RECEIVER =
		"(?<![\\w.])((?:\\w+\\.)*\\w+)";

	private static final Pattern _ftlDirectivePattern = Pattern.compile(
		"^\\s*(?:<#--.*?-->\\s*)*<#ftl\\b[^>]*>", Pattern.DOTALL);
	private static final Pattern _functionCallPattern = Pattern.compile(
		StringBundler.concat(
			_FUNCTION_NAME, "\\(\\s*[\\w.]+\\s*,\\s*", _REGEX_FIELD_NAME,
			"\\s*\\)"));
	private static final Pattern[] _readPatterns = {
		Pattern.compile(
			StringBundler.concat(
				_REGEX_RECEIVER, "\\.getField\\(\\s*", _REGEX_FIELD_NAME,
				"\\s*\\)(?:\\.getValue\\(\\s*\\)|\\.value\\b)")),
		Pattern.compile(
			StringBundler.concat(
				_REGEX_RECEIVER, "\\.get\\(\\s*(?:locale\\s*,\\s*)?",
				_REGEX_FIELD_NAME, "\\s*\\)"))
	};

	private final String _getSearchDocumentLocalizedValueFunction;

}