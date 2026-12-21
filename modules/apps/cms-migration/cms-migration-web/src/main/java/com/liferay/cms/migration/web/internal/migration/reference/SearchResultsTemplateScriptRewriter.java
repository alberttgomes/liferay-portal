/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.reference;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.StringUtil;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Albert Gomes Cabral
 */
public class SearchResultsTemplateScriptRewriter {

	public static final String FIELD_NAME = "objectEntryTitle";

	public SearchResultsTemplateScriptRewriter() throws Exception {
		_getSearchDocumentLocalizedValueFunction = StringUtil.read(
			SearchResultsTemplateScriptRewriter.class.getClassLoader(),
			"com/liferay/cms/migration/web/internal/migration/template" +
				"/dependencies/get_search_document_localized_value.ftl");
	}

	public Result rewrite(String script) {
		Result result = new Result();

		result._script = script;

		if (!script.contains(FIELD_NAME)) {
			return result;
		}

		// The function is written with the angle bracket syntax, so adding it
		// to a template written with the square bracket syntax breaks it

		if (script.contains("[#") && !script.contains("<#")) {
			result._unsupported = true;

			return result;
		}

		Matcher matcher = _readPattern.matcher(script);

		String newScript = matcher.replaceAll(
			StringBundler.concat(_FUNCTION_NAME, "($1, \"", FIELD_NAME, "\")"));

		matcher = _functionCallPattern.matcher(newScript);

		String remainingScript = matcher.replaceAll(StringPool.BLANK);

		if (remainingScript.contains(FIELD_NAME)) {
			result._unsupported = true;
		}

		if (newScript.equals(script)) {
			return result;
		}

		if (!newScript.contains("<#function " + _FUNCTION_NAME)) {
			newScript = StringBundler.concat(
				_getSearchDocumentLocalizedValueFunction, StringPool.NEW_LINE,
				newScript);
		}

		result._script = newScript;

		return result;
	}

	public static class Result {

		public String getScript() {
			return _script;
		}

		public boolean isUnsupported() {
			return _unsupported;
		}

		private String _script;
		private boolean _unsupported;

	}

	private static final String _FUNCTION_NAME =
		"getSearchDocumentLocalizedValue";

	private static final String _REGEX_FIELD_NAME =
		"[\"']" + FIELD_NAME + "[\"']";

	private static final Pattern _functionCallPattern = Pattern.compile(
		StringBundler.concat(
			_FUNCTION_NAME, "\\(\\s*[\\w.]+\\s*,\\s*", _REGEX_FIELD_NAME,
			"\\s*\\)"));
	private static final Pattern _readPattern = Pattern.compile(
		StringBundler.concat(
			"(?<![\\w.])((?:\\w+\\.)*\\w+)\\.(?:getField\\(\\s*",
			_REGEX_FIELD_NAME,
			"\\s*\\)(?:\\.getValue\\(\\s*\\)|\\.value\\b)|get\\(\\s*",
			"(?:locale\\s*,\\s*)?", _REGEX_FIELD_NAME, "\\s*\\))"));

	private final String _getSearchDocumentLocalizedValueFunction;

}